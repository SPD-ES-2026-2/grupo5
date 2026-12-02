package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Processador da etapa 1: desserializa o evento, confere o DTO e registra no log de onde veio, para onde iria e
 * qual registro foi alterado. Mensagens inválidas são registradas como aviso e descartadas.
 */
public class RegistradorEventos implements ProcessadorEventos {

    private static final Logger LOG = LoggerFactory.getLogger(RegistradorEventos.class);

    private final AtomicLong recebidos = new AtomicLong();
    private final AtomicLong invalidos = new AtomicLong();

    /**
     * Desserializa e registra o evento.
     *
     * @param canal    canal em que a mensagem chegou
     * @param mensagem JSON do evento
     */
    @Override
    public void processar(String canal, String mensagem) {
        recebidos.incrementAndGet();
        try {
            EventoSincronizacao evento = EventoSincronizacao.deJson(mensagem);
            RegistroSincronizavel dados = evento.dados();
            LOG.info("[{} → {}] {} {} id={} atualizadoEm={} excluido={} (eventId={}, canal={})",
                    evento.source(), evento.source().oposta(), evento.operation(), evento.entity(), dados.id(),
                    dados.atualizadoEm(), dados.excluido(), evento.eventId(), canal);
        } catch (RuntimeException e) {
            invalidos.incrementAndGet();
            LOG.warn("Mensagem descartada no canal {}: {}", canal, e.getMessage());
        }
    }

    /**
     * Total de mensagens recebidas desde o início.
     *
     * @return quantidade de mensagens
     */
    public long getRecebidos() {
        return recebidos.get();
    }

    /**
     * Total de mensagens descartadas por estarem inválidas.
     *
     * @return quantidade de mensagens inválidas
     */
    public long getInvalidos() {
        return invalidos.get();
    }
}
