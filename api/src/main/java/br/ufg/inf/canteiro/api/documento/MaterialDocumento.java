package br.ufg.inf.canteiro.api.documento;

import br.ufg.inf.canteiro.comum.dominio.Unidade;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;

/**
 * Material de construção (coleção {@code materiais}). O custo é gravado como {@code Decimal128}.
 */
@Document("materiais")
public class MaterialDocumento extends DocumentoBase {

    private String nome;
    private Unidade unidade;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal custoUnitario;

    /**
     * Construtor vazio exigido pelo Spring Data.
     */
    public MaterialDocumento() {
        // sem estado inicial
    }

    /**
     * Devolve: nome.
     *
     * @return nome
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define: nome.
     *
     * @param nome nome
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Devolve: unidade de medida.
     *
     * @return unidade de medida
     */
    public Unidade getUnidade() {
        return unidade;
    }

    /**
     * Define: unidade de medida.
     *
     * @param unidade unidade de medida
     */
    public void setUnidade(Unidade unidade) {
        this.unidade = unidade;
    }

    /**
     * Devolve: custo unitário atual.
     *
     * @return custo unitário atual
     */
    public BigDecimal getCustoUnitario() {
        return custoUnitario;
    }

    /**
     * Define: custo unitário atual.
     *
     * @param custoUnitario custo unitário atual
     */
    public void setCustoUnitario(BigDecimal custoUnitario) {
        this.custoUnitario = custoUnitario;
    }
}
