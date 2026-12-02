package br.ufg.inf.canteiro.api.documento;

import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dominio.TipoOcorrencia;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Ocorrência do diário de uma etapa (coleção {@code ocorrencias}), referenciando a etapa por {@code etapaId}.
 */
@Document("ocorrencias")
public class OcorrenciaDocumento extends DocumentoBase {

    private String etapaId;
    private Instant dataHora;
    private TipoOcorrencia tipo;
    private Gravidade gravidade;
    private String descricao;
    private int impactoDias;

    /**
     * Construtor vazio exigido pelo Spring Data.
     */
    public OcorrenciaDocumento() {
        // sem estado inicial
    }

    /**
     * Devolve: id da etapa a que pertence.
     *
     * @return id da etapa a que pertence
     */
    public String getEtapaId() {
        return etapaId;
    }

    /**
     * Define: id da etapa a que pertence.
     *
     * @param etapaId id da etapa a que pertence
     */
    public void setEtapaId(String etapaId) {
        this.etapaId = etapaId;
    }

    /**
     * Devolve: instante da ocorrência.
     *
     * @return instante da ocorrência
     */
    public Instant getDataHora() {
        return dataHora;
    }

    /**
     * Define: instante da ocorrência.
     *
     * @param dataHora instante da ocorrência
     */
    public void setDataHora(Instant dataHora) {
        this.dataHora = dataHora;
    }

    /**
     * Devolve: tipo da ocorrência.
     *
     * @return tipo da ocorrência
     */
    public TipoOcorrencia getTipo() {
        return tipo;
    }

    /**
     * Define: tipo da ocorrência.
     *
     * @param tipo tipo da ocorrência
     */
    public void setTipo(TipoOcorrencia tipo) {
        this.tipo = tipo;
    }

    /**
     * Devolve: gravidade.
     *
     * @return gravidade
     */
    public Gravidade getGravidade() {
        return gravidade;
    }

    /**
     * Define: gravidade.
     *
     * @param gravidade gravidade
     */
    public void setGravidade(Gravidade gravidade) {
        this.gravidade = gravidade;
    }

    /**
     * Devolve: descrição.
     *
     * @return descrição
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * Define: descrição.
     *
     * @param descricao descrição
     */
    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Devolve: dias de impacto no prazo.
     *
     * @return dias de impacto no prazo
     */
    public int getImpactoDias() {
        return impactoDias;
    }

    /**
     * Define: dias de impacto no prazo.
     *
     * @param impactoDias dias de impacto no prazo
     */
    public void setImpactoDias(int impactoDias) {
        this.impactoDias = impactoDias;
    }
}
