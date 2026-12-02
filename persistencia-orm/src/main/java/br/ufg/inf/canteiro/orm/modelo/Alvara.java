package br.ufg.inf.canteiro.orm.modelo;

import br.ufg.inf.canteiro.orm.persister.LocalDatePersister;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.LocalDate;

/**
 * Alvará de construção (tabela {@code alvara}): relação <b>1:1</b> com {@link Obra}.
 *
 * <p>A chave estrangeira {@code obra_id} fica nesta tabela. O "no máximo um alvará ativo por obra" é garantido
 * pelo índice único parcial {@code ux_alvara_obra} ({@code WHERE excluido = 0}), criado pelo
 * {@link br.ufg.inf.canteiro.orm.Banco}; não se usa {@code unique = true} porque ele contaria também os excluídos.</p>
 */
@DatabaseTable(tableName = Alvara.TABELA)
public class Alvara extends EntidadeBase {

    /** Nome da tabela. */
    public static final String TABELA = "alvara";
    /** Coluna da chave estrangeira para a obra. */
    public static final String COLUNA_OBRA = "obra_id";
    /** Coluna do número do alvará. */
    public static final String COLUNA_NUMERO = "numero";

    @DatabaseField(foreign = true, columnName = COLUNA_OBRA, canBeNull = false, index = true,
            columnDefinition = "VARCHAR REFERENCES obra(id)")
    private Obra obra;

    @DatabaseField(columnName = COLUNA_NUMERO, canBeNull = false)
    private String numero;

    @DatabaseField(columnName = "orgao_emissor", canBeNull = false)
    private String orgaoEmissor;

    @DatabaseField(columnName = "data_emissao", canBeNull = false, persisterClass = LocalDatePersister.class)
    private LocalDate dataEmissao;

    @DatabaseField(columnName = "data_validade", canBeNull = false, persisterClass = LocalDatePersister.class)
    private LocalDate dataValidade;

    /** Construtor vazio exigido pelo ORMLite. */
    public Alvara() {
    }

    /**
     * Devolve a obra do alvará (só o id preenchido, sem auto-refresh).
     *
     * @return obra referenciada
     */
    public Obra getObra() {
        return obra;
    }

    /**
     * Define a obra do alvará.
     *
     * @param obra obra referenciada
     */
    public void setObra(Obra obra) {
        this.obra = obra;
    }

    /**
     * Devolve o id da obra (atalho para {@code getObra().getId()}).
     *
     * @return id da obra, ou {@code null}
     */
    public String getObraId() {
        return idDe(obra);
    }

    /**
     * Devolve o número do alvará.
     *
     * @return número
     */
    public String getNumero() {
        return numero;
    }

    /**
     * Define o número do alvará.
     *
     * @param numero número (até 40, único entre os ativos)
     */
    public void setNumero(String numero) {
        this.numero = numero;
    }

    /**
     * Devolve o órgão emissor.
     *
     * @return órgão emissor
     */
    public String getOrgaoEmissor() {
        return orgaoEmissor;
    }

    /**
     * Define o órgão emissor.
     *
     * @param orgaoEmissor órgão emissor (até 120)
     */
    public void setOrgaoEmissor(String orgaoEmissor) {
        this.orgaoEmissor = orgaoEmissor;
    }

    /**
     * Devolve a data de emissão.
     *
     * @return data de emissão
     */
    public LocalDate getDataEmissao() {
        return dataEmissao;
    }

    /**
     * Define a data de emissão.
     *
     * @param dataEmissao data de emissão
     */
    public void setDataEmissao(LocalDate dataEmissao) {
        this.dataEmissao = dataEmissao;
    }

    /**
     * Devolve a data de validade.
     *
     * @return data de validade
     */
    public LocalDate getDataValidade() {
        return dataValidade;
    }

    /**
     * Define a data de validade.
     *
     * @param dataValidade data de validade ({@code > dataEmissao})
     */
    public void setDataValidade(LocalDate dataValidade) {
        this.dataValidade = dataValidade;
    }
}
