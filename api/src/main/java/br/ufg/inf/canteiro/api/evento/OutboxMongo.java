package br.ufg.inf.canteiro.api.evento;

import br.ufg.inf.canteiro.api.documento.EventoPendente;
import br.ufg.inf.canteiro.api.repositorio.EventoPendenteRepositorio;
import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.List;

/**
 * Outbox da API: guarda no MongoDB (coleção {@code outbox}) os eventos cuja publicação no Redis falhou e os
 * reenvia periodicamente (padrão: a cada 15 s, ver {@code docs/07-decisoes.md}, D14).
 *
 * <p>O evento é reenviado com o mesmo JSON (mesmo {@code eventId}), então uma eventual duplicata é descartada
 * pela idempotência do integrador.</p>
 */
@Component
public class OutboxMongo {

    private static final Logger LOG = LoggerFactory.getLogger(OutboxMongo.class);

    private final EventoPendenteRepositorio repositorio;
    private final CanalPublicacao canal;
    private final Clock relogio;

    /**
     * Cria o outbox.
     *
     * @param repositorio coleção {@code outbox}
     * @param canal       canal de publicação (Redis)
     * @param relogio     relógio da aplicação
     */
    public OutboxMongo(EventoPendenteRepositorio repositorio, CanalPublicacao canal, Clock relogio) {
        this.repositorio = repositorio;
        this.canal = canal;
        this.relogio = relogio;
    }

    /**
     * Guarda um evento que não pôde ser publicado. Nunca lança exceção: se nem o MongoDB aceitar a gravação,
     * o evento é registrado no log de erro.
     *
     * @param evento evento não publicado
     * @param erro   motivo da falha de publicação
     */
    public void guardar(EventoSincronizacao evento, String erro) {
        try {
            repositorio.save(EventoPendente.de(evento, erro, relogio.instant()));
            LOG.warn("Evento {} ({} {}) guardado no outbox: {}", evento.eventId(), evento.operation(),
                    evento.entity(), erro);
        } catch (RuntimeException e) {
            LOG.error("Evento {} perdido: falhou a publicação ({}) e a gravação no outbox. JSON: {}",
                    evento.eventId(), erro, evento.paraJson(), e);
        }
    }

    /**
     * Tenta publicar de novo os eventos pendentes, do mais antigo para o mais novo. Os publicados saem do outbox;
     * na primeira falha a rodada é interrompida (o Redis provavelmente continua fora) e a tentativa é registrada.
     *
     * @return quantidade de eventos publicados nesta rodada
     */
    @Scheduled(fixedDelayString = "${canteiro.outbox.intervalo:15s}",
            initialDelayString = "${canteiro.outbox.intervalo:15s}")
    public int reenviarPendentes() {
        List<EventoPendente> pendentes;
        try {
            pendentes = repositorio.findTop100ByOrderByCriadoEmAsc();
        } catch (RuntimeException e) {
            LOG.warn("Não foi possível ler o outbox: {}", e.getMessage());
            return 0;
        }
        int publicados = 0;
        for (EventoPendente pendente : pendentes) {
            try {
                canal.publicar(CanalRedis.CRUD, pendente.getJson());
            } catch (RuntimeException e) {
                pendente.registrarFalha(e.getMessage(), relogio.instant());
                salvarSemFalhar(pendente);
                LOG.debug("Reenvio do outbox interrompido: {}", e.getMessage());
                break;
            }
            removerSemFalhar(pendente);
            publicados++;
        }
        if (publicados > 0) {
            LOG.info("Outbox: {} evento(s) reenviado(s)", publicados);
        }
        return publicados;
    }

    private void salvarSemFalhar(EventoPendente pendente) {
        try {
            repositorio.save(pendente);
        } catch (RuntimeException e) {
            LOG.warn("Não foi possível atualizar o evento {} no outbox: {}", pendente.getEventId(), e.getMessage());
        }
    }

    private void removerSemFalhar(EventoPendente pendente) {
        try {
            repositorio.deleteById(pendente.getEventId());
        } catch (RuntimeException e) {
            // o evento será publicado de novo; o integrador descarta a duplicata pelo eventId
            LOG.warn("Evento {} publicado, mas não removido do outbox: {}", pendente.getEventId(), e.getMessage());
        }
    }
}
