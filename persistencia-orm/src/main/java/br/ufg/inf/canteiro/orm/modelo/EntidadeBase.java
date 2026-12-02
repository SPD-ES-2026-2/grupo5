package br.ufg.inf.canteiro.orm.modelo;

import br.ufg.inf.canteiro.orm.persister.InstantPersister;
import com.j256.ormlite.field.DatabaseField;

import java.time.Instant;
import java.util.Objects;

/**
 * Atributos comuns a toda entidade sincronizável (modelo de domínio §1): identificador UUID, carimbos de tempo
 * em UTC e exclusão lógica. Não é uma tabela: cada subclasse herda estas colunas.
 *
 * <p>Os carimbos de tempo e a exclusão são preenchidos pelos repositórios; a aplicação não deve alterá-los à mão.</p>
 */
public abstract class EntidadeBase {

    /** Coluna do identificador. */
    public static final String COLUNA_ID = "id";
    /** Coluna do instante de criação. */
    public static final String COLUNA_CRIADO_EM = "criado_em";
    /** Coluna do instante da última escrita. */
    public static final String COLUNA_ATUALIZADO_EM = "atualizado_em";
    /** Coluna da exclusão lógica (gravada como inteiro 0/1 no SQLite). */
    public static final String COLUNA_EXCLUIDO = "excluido";

    @DatabaseField(id = true, columnName = COLUNA_ID)
    private String id;

    @DatabaseField(columnName = COLUNA_CRIADO_EM, canBeNull = false, persisterClass = InstantPersister.class)
    private Instant criadoEm;

    @DatabaseField(columnName = COLUNA_ATUALIZADO_EM, canBeNull = false, persisterClass = InstantPersister.class)
    private Instant atualizadoEm;

    @DatabaseField(columnName = COLUNA_EXCLUIDO, canBeNull = false, defaultValue = "false")
    private boolean excluido;

    /** Construtor vazio exigido pelo ORMLite. */
    protected EntidadeBase() {
    }

    /**
     * Devolve o identificador UUID.
     *
     * @return id da entidade
     */
    public String getId() {
        return id;
    }

    /**
     * Define o identificador UUID.
     *
     * @param id id da entidade
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Devolve o instante de criação (UTC).
     *
     * @return instante de criação
     */
    public Instant getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define o instante de criação (UTC).
     *
     * @param criadoEm instante de criação
     */
    public void setCriadoEm(Instant criadoEm) {
        this.criadoEm = criadoEm;
    }

    /**
     * Devolve o instante da última escrita (UTC), base do "última escrita vence".
     *
     * @return instante da última escrita
     */
    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    /**
     * Define o instante da última escrita (UTC).
     *
     * @param atualizadoEm instante da última escrita
     */
    public void setAtualizadoEm(Instant atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    /**
     * Indica se o registro foi excluído logicamente.
     *
     * @return {@code true} se excluído
     */
    public boolean isExcluido() {
        return excluido;
    }

    /**
     * Marca ou desmarca a exclusão lógica.
     *
     * @param excluido {@code true} para excluído
     */
    public void setExcluido(boolean excluido) {
        this.excluido = excluido;
    }

    /**
     * Duas entidades são iguais quando têm a mesma classe e o mesmo id.
     *
     * @param o outro objeto
     * @return {@code true} se representam o mesmo registro
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        return id != null && id.equals(((EntidadeBase) o).id);
    }

    /**
     * Hash baseado no id.
     *
     * @return hash do id
     */
    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    /**
     * Representação curta para logs.
     *
     * @return nome da classe e id
     */
    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + id + "]";
    }

    /**
     * Devolve o id de uma entidade referenciada (chave estrangeira), aceitando referência nula.
     *
     * @param entidade entidade referenciada (pode ser nula)
     * @return id ou {@code null}
     */
    protected static String idDe(EntidadeBase entidade) {
        return entidade == null ? null : entidade.getId();
    }
}
