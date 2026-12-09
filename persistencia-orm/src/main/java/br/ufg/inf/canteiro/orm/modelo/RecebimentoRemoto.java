package br.ufg.inf.canteiro.orm.modelo;

import br.ufg.inf.canteiro.orm.persister.InstantPersister;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.Instant;

/**
 * Registro de uma alteração vinda do escritório e aplicada no SQLite pelo integrador (tabela
 * {@value #TABELA}). Não é sincronizada: serve para o desktop saber que há dados novos e avisar o usuário.
 */
@DatabaseTable(tableName = RecebimentoRemoto.TABELA)
public class RecebimentoRemoto {

    /** Nome da tabela. */
    public static final String TABELA = "recebimento_remoto";
    /** Coluna do instante do recebimento. */
    public static final String COLUNA_RECEBIDO_EM = "recebido_em";

    @DatabaseField(id = true, columnName = "id")
    private String id;

    @DatabaseField(columnName = "entidade", canBeNull = false)
    private String entidade;

    @DatabaseField(columnName = "registro_id", canBeNull = false)
    private String registroId;

    @DatabaseField(columnName = "excluido", canBeNull = false)
    private boolean excluido;

    @DatabaseField(columnName = COLUNA_RECEBIDO_EM, canBeNull = false, index = true,
            persisterClass = InstantPersister.class)
    private Instant recebidoEm;

    /** Construtor exigido pelo ORMLite. */
    public RecebimentoRemoto() {
        // usado pelo ORMLite
    }

    /**
     * Cria o registro.
     *
     * @param id         identificador do recebimento (UUID)
     * @param entidade   nome da entidade (ex.: {@code Etapa})
     * @param registroId id do registro alterado
     * @param excluido   {@code true} se a alteração foi uma exclusão
     * @param recebidoEm instante em que foi aplicada
     */
    public RecebimentoRemoto(String id, String entidade, String registroId, boolean excluido, Instant recebidoEm) {
        this.id = id;
        this.entidade = entidade;
        this.registroId = registroId;
        this.excluido = excluido;
        this.recebidoEm = recebidoEm;
    }

    /**
     * Identificador do recebimento.
     *
     * @return UUID
     */
    public String getId() {
        return id;
    }

    /**
     * Nome da entidade alterada.
     *
     * @return ex.: {@code Etapa}
     */
    public String getEntidade() {
        return entidade;
    }

    /**
     * Id do registro alterado.
     *
     * @return id do registro
     */
    public String getRegistroId() {
        return registroId;
    }

    /**
     * Indica se a alteração foi uma exclusão.
     *
     * @return {@code true} se o registro foi excluído
     */
    public boolean isExcluido() {
        return excluido;
    }

    /**
     * Instante em que a alteração foi aplicada no SQLite.
     *
     * @return instante (UTC)
     */
    public Instant getRecebidoEm() {
        return recebidoEm;
    }
}
