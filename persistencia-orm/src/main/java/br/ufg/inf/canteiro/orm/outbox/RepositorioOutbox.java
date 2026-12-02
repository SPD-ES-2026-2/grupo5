package br.ufg.inf.canteiro.orm.outbox;

import br.ufg.inf.canteiro.orm.Banco;
import br.ufg.inf.canteiro.orm.PersistenciaException;
import br.ufg.inf.canteiro.orm.modelo.RegistroOutbox;
import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.stmt.QueryBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Consulta e atualiza a tabela {@code outbox}. É o que o {@code PublicadorOutbox} do desktop usa a cada ciclo:
 * {@link #listarPendentes(int)} → publica cada {@code payload} → {@link #marcarPublicado(String)} ou, se o Redis
 * estiver fora, {@link #incrementarTentativas(String)}.
 */
public class RepositorioOutbox {

    private static final Logger LOG = LoggerFactory.getLogger(RepositorioOutbox.class);

    private final Banco banco;
    private final Dao<RegistroOutbox, String> dao;

    /**
     * Cria o repositório sobre o banco informado.
     *
     * @param banco banco SQLite aberto
     */
    public RepositorioOutbox(Banco banco) {
        this.banco = Objects.requireNonNull(banco, "banco");
        this.dao = banco.dao(RegistroOutbox.class);
    }

    /**
     * Lista os registros ainda não publicados ({@code publicado_em IS NULL}), do mais antigo para o mais novo.
     *
     * @param limite quantidade máxima de registros ({@code > 0})
     * @return até {@code limite} registros pendentes, em ordem de {@code criado_em}
     * @throws IllegalArgumentException se o limite não for positivo
     * @throws PersistenciaException    se a consulta falhar
     */
    public List<RegistroOutbox> listarPendentes(int limite) {
        if (limite <= 0) {
            throw new IllegalArgumentException("O limite deve ser positivo: " + limite);
        }
        try {
            QueryBuilder<RegistroOutbox, String> qb = dao.queryBuilder();
            qb.where().isNull(RegistroOutbox.COLUNA_PUBLICADO_EM);
            qb.orderBy(RegistroOutbox.COLUNA_CRIADO_EM, true).limit((long) limite);
            return qb.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar pendentes do outbox", e);
        }
    }

    /**
     * Lista todos os registros do outbox (publicados ou não), em ordem de {@code criado_em}.
     *
     * @return registros do outbox
     * @throws PersistenciaException se a consulta falhar
     */
    public List<RegistroOutbox> listarTodos() {
        try {
            return dao.queryBuilder().orderBy(RegistroOutbox.COLUNA_CRIADO_EM, true).query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar o outbox", e);
        }
    }

    /**
     * Busca um registro pelo id (= {@code eventId}).
     *
     * @param id id do registro
     * @return o registro, se existir
     * @throws PersistenciaException se a consulta falhar
     */
    public Optional<RegistroOutbox> buscarPorId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(dao.queryForId(id));
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao buscar registro do outbox " + id, e);
        }
    }

    /**
     * Marca o registro como publicado agora (relógio do {@link Banco}).
     *
     * @param id id do registro
     * @return {@code true} se o registro existia e foi marcado
     * @throws PersistenciaException se a gravação falhar
     */
    public boolean marcarPublicado(String id) {
        return marcarPublicado(id, banco.getRelogio().instant());
    }

    /**
     * Marca o registro como publicado no instante informado.
     *
     * @param id          id do registro
     * @param publicadoEm instante da publicação
     * @return {@code true} se o registro existia e foi marcado
     * @throws PersistenciaException se a gravação falhar
     */
    public boolean marcarPublicado(String id, Instant publicadoEm) {
        Objects.requireNonNull(publicadoEm, "publicadoEm");
        return alterar(id, r -> r.setPublicadoEm(publicadoEm));
    }

    /**
     * Soma uma falha de publicação ao registro, que continua pendente.
     *
     * @param id id do registro
     * @return {@code true} se o registro existia e foi alterado
     * @throws PersistenciaException se a gravação falhar
     */
    public boolean incrementarTentativas(String id) {
        return alterar(id, r -> r.setTentativas(r.getTentativas() + 1));
    }

    /**
     * Conta os registros pendentes (para a barra de status "N eventos pendentes").
     *
     * @return quantidade de registros com {@code publicado_em IS NULL}
     * @throws PersistenciaException se a consulta falhar
     */
    public long contarPendentes() {
        try {
            QueryBuilder<RegistroOutbox, String> qb = dao.queryBuilder();
            qb.where().isNull(RegistroOutbox.COLUNA_PUBLICADO_EM);
            return qb.countOf();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao contar pendentes do outbox", e);
        }
    }

    /**
     * Conta todos os registros do outbox.
     *
     * @return quantidade total de registros
     * @throws PersistenciaException se a consulta falhar
     */
    public long contar() {
        try {
            return dao.countOf();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao contar o outbox", e);
        }
    }

    private boolean alterar(String id, java.util.function.Consumer<RegistroOutbox> alteracao) {
        return banco.emTransacao(() -> {
            RegistroOutbox registro = id == null ? null : dao.queryForId(id);
            if (registro == null) {
                LOG.warn("Registro do outbox não encontrado: {}", id);
                return false;
            }
            alteracao.accept(registro);
            dao.update(registro);
            return true;
        });
    }
}
