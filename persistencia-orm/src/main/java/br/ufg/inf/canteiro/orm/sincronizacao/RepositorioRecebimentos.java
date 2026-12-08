package br.ufg.inf.canteiro.orm.sincronizacao;

import br.ufg.inf.canteiro.orm.Banco;
import br.ufg.inf.canteiro.orm.PersistenciaException;
import br.ufg.inf.canteiro.orm.modelo.RecebimentoRemoto;
import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.stmt.DeleteBuilder;
import com.j256.ormlite.stmt.QueryBuilder;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Acesso à tabela {@code recebimento_remoto}: o que o integrador aplicou no SQLite vindo do escritório.
 */
public class RepositorioRecebimentos {

    private final Dao<RecebimentoRemoto, String> dao;

    /**
     * Cria o repositório.
     *
     * @param banco banco SQLite aberto
     */
    public RepositorioRecebimentos(Banco banco) {
        this.dao = Objects.requireNonNull(banco, "banco").dao(RecebimentoRemoto.class);
    }

    /**
     * Registra uma alteração aplicada. Chamado dentro da transação que gravou o registro.
     *
     * @param entidade   nome da entidade
     * @param registroId id do registro alterado
     * @param excluido   {@code true} se foi uma exclusão
     * @param instante   instante da aplicação
     * @return o registro gravado
     */
    public RecebimentoRemoto registrar(String entidade, String registroId, boolean excluido, Instant instante) {
        RecebimentoRemoto r = new RecebimentoRemoto(UUID.randomUUID().toString(), entidade, registroId, excluido,
                instante);
        try {
            dao.create(r);
            return r;
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao registrar recebimento de " + entidade + " " + registroId, e);
        }
    }

    /**
     * Lista as alterações recebidas depois de um instante, da mais antiga para a mais nova.
     *
     * @param depoisDe instante de corte (exclusivo); {@code null} lista desde o início
     * @param limite   quantidade máxima
     * @return recebimentos
     */
    public List<RecebimentoRemoto> listarDepoisDe(Instant depoisDe, int limite) {
        if (limite <= 0) {
            throw new IllegalArgumentException("O limite deve ser positivo: " + limite);
        }
        try {
            QueryBuilder<RecebimentoRemoto, String> qb = dao.queryBuilder();
            if (depoisDe != null) {
                qb.where().gt(RecebimentoRemoto.COLUNA_RECEBIDO_EM, depoisDe);
            }
            return qb.orderBy(RecebimentoRemoto.COLUNA_RECEBIDO_EM, true).limit((long) limite).query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar recebimentos", e);
        }
    }

    /**
     * Conta as alterações recebidas depois de um instante.
     *
     * @param depoisDe instante de corte (exclusivo); {@code null} conta todas
     * @return quantidade
     */
    public long contarDepoisDe(Instant depoisDe) {
        try {
            QueryBuilder<RecebimentoRemoto, String> qb = dao.queryBuilder();
            if (depoisDe != null) {
                qb.where().gt(RecebimentoRemoto.COLUNA_RECEBIDO_EM, depoisDe);
            }
            return qb.countOf();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao contar recebimentos", e);
        }
    }

    /**
     * Instante do recebimento mais recente.
     *
     * @return instante, ou {@code null} se nunca houve recebimento
     */
    public Instant ultimoInstante() {
        try {
            RecebimentoRemoto ultimo = dao.queryBuilder()
                    .orderBy(RecebimentoRemoto.COLUNA_RECEBIDO_EM, false).limit(1L).queryForFirst();
            return ultimo == null ? null : ultimo.getRecebidoEm();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao consultar o último recebimento", e);
        }
    }

    /**
     * Apaga os recebimentos anteriores a um instante (a tabela é só um aviso, não precisa de histórico longo).
     *
     * @param antesDe instante de corte (exclusivo)
     * @return quantidade apagada
     */
    public int limparAntesDe(Instant antesDe) {
        Objects.requireNonNull(antesDe, "antesDe");
        try {
            DeleteBuilder<RecebimentoRemoto, String> db = dao.deleteBuilder();
            db.where().lt(RecebimentoRemoto.COLUNA_RECEBIDO_EM, antesDe);
            return db.delete();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao limpar recebimentos", e);
        }
    }
}
