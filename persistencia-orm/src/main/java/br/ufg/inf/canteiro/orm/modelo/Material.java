package br.ufg.inf.canteiro.orm.modelo;

import br.ufg.inf.canteiro.comum.dominio.Unidade;
import com.j256.ormlite.dao.ForeignCollection;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.field.ForeignCollectionField;
import com.j256.ormlite.table.DatabaseTable;

import java.math.BigDecimal;

/**
 * Material de construção (tabela {@code material}). Participa da relação N:M Material–Etapa pela associativa
 * {@link Consumo}, navegável por {@link #getConsumos()}.
 *
 * <p>O custo usa {@code DataType.BIG_DECIMAL}, gravado como texto ({@code "35.90"}), que preserva a escala
 * exatamente. {@code BIG_DECIMAL_NUMERIC} não serve no SQLite: a coluna fica com afinidade {@code NUMERIC} e o
 * SQLite converte o valor para {@code REAL}, perdendo a escala ({@code 35.90} volta como {@code 35.9}).</p>
 */
@DatabaseTable(tableName = Material.TABELA)
public class Material extends EntidadeBase {

    /** Nome da tabela. */
    public static final String TABELA = "material";
    /** Coluna do nome. */
    public static final String COLUNA_NOME = "nome";
    /** Coluna da unidade de medida. */
    public static final String COLUNA_UNIDADE = "unidade";

    @DatabaseField(columnName = COLUNA_NOME, canBeNull = false)
    private String nome;

    @DatabaseField(columnName = COLUNA_UNIDADE, canBeNull = false, dataType = DataType.ENUM_STRING)
    private Unidade unidade;

    @DatabaseField(columnName = "custo_unitario", canBeNull = false, dataType = DataType.BIG_DECIMAL)
    private BigDecimal custoUnitario;

    @ForeignCollectionField(eager = false, foreignFieldName = "material")
    private ForeignCollection<Consumo> consumos;

    /** Construtor vazio exigido pelo ORMLite. */
    public Material() {
    }

    /**
     * Cria uma referência ao material contendo só o id, para preencher chaves estrangeiras.
     *
     * @param id id do material (pode ser nulo)
     * @return material com apenas o id, ou {@code null} se o id for nulo
     */
    public static Material referencia(String id) {
        if (id == null) {
            return null;
        }
        Material material = new Material();
        material.setId(id);
        return material;
    }

    /**
     * Devolve o nome.
     *
     * @return nome
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define o nome.
     *
     * @param nome nome (2–100)
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Devolve a unidade de medida.
     *
     * @return unidade
     */
    public Unidade getUnidade() {
        return unidade;
    }

    /**
     * Define a unidade de medida.
     *
     * @param unidade unidade
     */
    public void setUnidade(Unidade unidade) {
        this.unidade = unidade;
    }

    /**
     * Devolve o custo unitário vigente.
     *
     * @return custo por unidade (escala 2)
     */
    public BigDecimal getCustoUnitario() {
        return custoUnitario;
    }

    /**
     * Define o custo unitário vigente. Consumos já lançados não mudam (guardam um snapshot).
     *
     * @param custoUnitario custo por unidade ({@code >= 0}, escala 2)
     */
    public void setCustoUnitario(BigDecimal custoUnitario) {
        this.custoUnitario = custoUnitario;
    }

    /**
     * Devolve os consumos deste material (metade da relação N:M), carregados sob demanda.
     *
     * @return coleção preguiçosa, ou {@code null} se a entidade não veio de um DAO
     */
    public ForeignCollection<Consumo> getConsumos() {
        return consumos;
    }
}
