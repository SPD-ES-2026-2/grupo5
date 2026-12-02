package br.ufg.inf.canteiro.api.documento;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Consumo de material em etapa (coleção {@code consumos}): lado documental da relação N:M,
 * com referências {@code materialId} e {@code etapaId}. Valores decimais gravados como {@code Decimal128}.
 */
@Document("consumos")
public class ConsumoDocumento extends DocumentoBase {

    private String materialId;
    private String etapaId;
    private LocalDate data;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal quantidade;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal custoUnitarioNaData;

    /**
     * Construtor vazio exigido pelo Spring Data.
     */
    public ConsumoDocumento() {
        // sem estado inicial
    }

    /**
     * Devolve: id do material.
     *
     * @return id do material
     */
    public String getMaterialId() {
        return materialId;
    }

    /**
     * Define: id do material.
     *
     * @param materialId id do material
     */
    public void setMaterialId(String materialId) {
        this.materialId = materialId;
    }

    /**
     * Devolve: id da etapa.
     *
     * @return id da etapa
     */
    public String getEtapaId() {
        return etapaId;
    }

    /**
     * Define: id da etapa.
     *
     * @param etapaId id da etapa
     */
    public void setEtapaId(String etapaId) {
        this.etapaId = etapaId;
    }

    /**
     * Devolve: data do consumo.
     *
     * @return data do consumo
     */
    public LocalDate getData() {
        return data;
    }

    /**
     * Define: data do consumo.
     *
     * @param data data do consumo
     */
    public void setData(LocalDate data) {
        this.data = data;
    }

    /**
     * Devolve: quantidade consumida.
     *
     * @return quantidade consumida
     */
    public BigDecimal getQuantidade() {
        return quantidade;
    }

    /**
     * Define: quantidade consumida.
     *
     * @param quantidade quantidade consumida
     */
    public void setQuantidade(BigDecimal quantidade) {
        this.quantidade = quantidade;
    }

    /**
     * Devolve: cópia do custo unitário do material no lançamento.
     *
     * @return cópia do custo unitário do material no lançamento
     */
    public BigDecimal getCustoUnitarioNaData() {
        return custoUnitarioNaData;
    }

    /**
     * Define: cópia do custo unitário do material no lançamento.
     *
     * @param custoUnitarioNaData cópia do custo unitário do material no lançamento
     */
    public void setCustoUnitarioNaData(BigDecimal custoUnitarioNaData) {
        this.custoUnitarioNaData = custoUnitarioNaData;
    }
}
