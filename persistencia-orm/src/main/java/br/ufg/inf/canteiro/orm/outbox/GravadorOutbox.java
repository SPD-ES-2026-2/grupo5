package br.ufg.inf.canteiro.orm.outbox;

import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import br.ufg.inf.canteiro.orm.Banco;
import br.ufg.inf.canteiro.orm.modelo.RegistroOutbox;
import com.j256.ormlite.dao.Dao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Objects;

/**
 * Grava no outbox o evento de sincronização de uma escrita local (origem {@link Origem#BD1}).
 *
 * <p>Os repositórios chamam {@link #registrar} <b>dentro</b> da transação da escrita; se a transação for desfeita,
 * o registro do outbox também é. Chamado fora de uma transação, abre a sua própria.</p>
 */
public class GravadorOutbox {

    private static final Logger LOG = LoggerFactory.getLogger(GravadorOutbox.class);

    private final Banco banco;
    private final Dao<RegistroOutbox, String> dao;
    private Instant ultimoCriadoEm = Instant.MIN;

    /**
     * Cria o gravador sobre o banco informado.
     *
     * @param banco banco SQLite aberto
     */
    public GravadorOutbox(Banco banco) {
        this.banco = Objects.requireNonNull(banco, "banco");
        this.dao = banco.dao(RegistroOutbox.class);
    }

    /**
     * Cria o {@link EventoSincronizacao} da operação e o grava no outbox como pendente.
     *
     * <p>O registro recebe {@code id = eventId}, {@code payload} = JSON do evento e {@code criado_em}
     * estritamente crescente dentro do processo (desempata gravações no mesmo instante do relógio, para que os
     * pendentes saiam na ordem em que foram gravados).</p>
     *
     * @param operacao operação realizada
     * @param dto      estado da entidade após a escrita (em {@code DELETE}, com {@code excluido = true})
     * @return o evento gravado
     * @throws IllegalArgumentException             se a operação for {@code DELETE} e o DTO não estiver excluído
     * @throws br.ufg.inf.canteiro.orm.PersistenciaException se a gravação falhar
     */
    public EventoSincronizacao registrar(TipoOperacao operacao, RegistroSincronizavel dto) {
        Objects.requireNonNull(operacao, "operacao");
        Objects.requireNonNull(dto, "dto");
        return banco.emTransacao(() -> {
            Instant agora = banco.getRelogio().instant();
            EventoSincronizacao evento = EventoSincronizacao.criar(operacao, Origem.BD1, dto, agora);
            RegistroOutbox registro = new RegistroOutbox();
            registro.setId(evento.eventId());
            registro.setEntidade(evento.entity());
            registro.setOperacao(operacao);
            registro.setPayload(evento.paraJson());
            registro.setCriadoEm(proximoCriadoEm(agora));
            registro.setTentativas(0);
            dao.create(registro);
            LOG.debug("Outbox: {} {} {} (evento {})", operacao, evento.entity(), dto.id(), evento.eventId());
            return evento;
        });
    }

    private synchronized Instant proximoCriadoEm(Instant agora) {
        Instant candidato = agora.isAfter(ultimoCriadoEm) ? agora : ultimoCriadoEm.plusNanos(1);
        ultimoCriadoEm = candidato;
        return candidato;
    }
}
