package br.ufg.inf.canteiro.api.evento;

import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Publica os eventos de sincronização das escritas feitas pela API (origem {@link Origem#BD2}) no canal
 * {@link CanalRedis#CRUD}.
 *
 * <p>Se a publicação falhar, o evento vai para o {@link OutboxMongo}, que o reenvia depois. A falha de
 * publicação <strong>nunca</strong> é propagada: a escrita no MongoDB já aconteceu e a requisição HTTP deve
 * terminar com sucesso.</p>
 */
@Component
public class PublicadorEventos {

    private static final Logger LOG = LoggerFactory.getLogger(PublicadorEventos.class);

    private final CanalPublicacao canal;
    private final OutboxMongo outbox;
    private final Clock relogio;

    /**
     * Cria o publicador.
     *
     * @param canal   canal de publicação (Redis)
     * @param outbox  destino dos eventos não publicados
     * @param relogio relógio usado no {@code timestamp} dos eventos
     */
    public PublicadorEventos(CanalPublicacao canal, OutboxMongo outbox, Clock relogio) {
        this.canal = canal;
        this.outbox = outbox;
        this.relogio = relogio;
    }

    /**
     * Monta e publica o evento de uma escrita feita pela API.
     *
     * @param operacao operação realizada
     * @param dto      estado do registro após a escrita (em {@code DELETE}, com {@code excluido = true})
     * @return o evento criado (publicado ou guardado no outbox)
     */
    public EventoSincronizacao publicar(TipoOperacao operacao, RegistroSincronizavel dto) {
        EventoSincronizacao evento = EventoSincronizacao.criar(operacao, Origem.BD2, dto, relogio.instant());
        publicar(evento);
        return evento;
    }

    /**
     * Publica um evento pronto. Em caso de falha, guarda-o no outbox; nunca lança exceção.
     *
     * @param evento evento a publicar
     * @return {@code true} se foi publicado no Redis; {@code false} se foi para o outbox
     */
    public boolean publicar(EventoSincronizacao evento) {
        try {
            canal.publicar(CanalRedis.CRUD, evento.paraJson());
            LOG.debug("Evento {} publicado: {} {}", evento.eventId(), evento.operation(), evento.entity());
            return true;
        } catch (RuntimeException e) {
            outbox.guardar(evento, e.getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        }
    }
}
