package br.ufg.inf.canteiro.orm.modelo;

import br.ufg.inf.canteiro.orm.persister.LocalDatePersister;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Consumo de material numa etapa (tabela {@code consumo}): entidade associativa da relação <b>N:M</b>
 * Material–Etapa, com atributos próprios (data, quantidade e o snapshot do custo unitário).
 *
 * <p>Valores decimais usam {@code DataType.BIG_DECIMAL} (texto), que preserva a escala; ver {@link Material}.</p>
 */
@DatabaseTable(tableName = Consumo.TABELA)
public class Consumo extends EntidadeBase {

    /** Nome da tabela. */
    public static final String TABELA = "consumo";
    /** Coluna da chave estrangeira para o material. */
    public static final String COLUNA_MATERIAL = "material_id";
    /** Coluna da chave estrangeira para a etapa. */
    public static final String COLUNA_ETAPA = "etapa_id";
    /** Coluna da data do consumo. */
    public static final String COLUNA_DATA = "data";

    @DatabaseField(foreign = true, columnName = COLUNA_MATERIAL, canBeNull = false, index = true,
            columnDefinition = "VARCHAR REFERENCES material(id)")
    private Material material;

    @DatabaseField(foreign = true, columnName = COLUNA_ETAPA, canBeNull = false, index = true,
            columnDefinition = "VARCHAR REFERENCES etapa(id)")
    private Etapa etapa;

    @DatabaseField(columnName = COLUNA_DATA, canBeNull = false, persisterClass = LocalDatePersister.class)
    private LocalDate data;

    @DatabaseField(columnName = "quantidade", canBeNull = false, dataType = DataType.BIG_DECIMAL)
    private BigDecimal quantidade;

    @DatabaseField(columnName = "custo_unitario_na_data", canBeNull = false, dataType = DataType.BIG_DECIMAL)
    private BigDecimal custoUnitarioNaData;

    /** Construtor vazio exigido pelo ORMLite. */
    public Consumo() {
    }

    /**
     * Devolve o material consumido (só o id preenchido, sem auto-refresh).
     *
     * @return material referenciado
     */
    public Material getMaterial() {
        return material;
    }

    /**
     * Define o material consumido.
     *
     * @param material material referenciado
     */
    public void setMaterial(Material material) {
        this.material = material;
    }

    /**
     * Devolve o id do material.
     *
     * @return id do material, ou {@code null}
     */
    public String getMaterialId() {
        return idDe(material);
    }

    /**
     * Devolve a etapa (só o id preenchido, sem auto-refresh).
     *
     * @return etapa referenciada
     */
    public Etapa getEtapa() {
        return etapa;
    }

    /**
     * Define a etapa.
     *
     * @param etapa etapa referenciada
     */
    public void setEtapa(Etapa etapa) {
        this.etapa = etapa;
    }

    /**
     * Devolve o id da etapa.
     *
     * @return id da etapa, ou {@code null}
     */
    public String getEtapaId() {
        return idDe(etapa);
    }

    /**
     * Devolve a data do consumo.
     *
     * @return data
     */
    public LocalDate getData() {
        return data;
    }

    /**
     * Define a data do consumo.
     *
     * @param data data (não futura)
     */
    public void setData(LocalDate data) {
        this.data = data;
    }

    /**
     * Devolve a quantidade consumida.
     *
     * @return quantidade (escala 3)
     */
    public BigDecimal getQuantidade() {
        return quantidade;
    }

    /**
     * Define a quantidade consumida.
     *
     * @param quantidade quantidade ({@code > 0}, escala 3)
     */
    public void setQuantidade(BigDecimal quantidade) {
        this.quantidade = quantidade;
    }

    /**
     * Devolve o custo unitário copiado do material no lançamento.
     *
     * @return custo unitário na data (escala 2)
     */
    public BigDecimal getCustoUnitarioNaData() {
        return custoUnitarioNaData;
    }

    /**
     * Define o custo unitário na data. O repositório preenche este valor com o custo do material.
     *
     * @param custoUnitarioNaData custo unitário na data
     */
    public void setCustoUnitarioNaData(BigDecimal custoUnitarioNaData) {
        this.custoUnitarioNaData = custoUnitarioNaData;
    }
}
