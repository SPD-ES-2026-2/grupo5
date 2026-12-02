package br.ufg.inf.canteiro.api.documento;

import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

/**
 * Etapa de uma obra (coleção {@code etapas}), referenciando a obra por {@code obraId}.
 */
@Document("etapas")
public class EtapaDocumento extends DocumentoBase {

    private String obraId;
    private String nome;
    private int ordem;
    private LocalDate dataInicioPrevista;
    private LocalDate dataFimPrevista;
    private int percentualConcluido;
    private StatusEtapa status;

    /**
     * Construtor vazio exigido pelo Spring Data.
     */
    public EtapaDocumento() {
        // sem estado inicial
    }

    /**
     * Devolve: id da obra a que pertence.
     *
     * @return id da obra a que pertence
     */
    public String getObraId() {
        return obraId;
    }

    /**
     * Define: id da obra a que pertence.
     *
     * @param obraId id da obra a que pertence
     */
    public void setObraId(String obraId) {
        this.obraId = obraId;
    }

    /**
     * Devolve: nome da etapa.
     *
     * @return nome da etapa
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define: nome da etapa.
     *
     * @param nome nome da etapa
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Devolve: ordem da etapa na obra.
     *
     * @return ordem da etapa na obra
     */
    public int getOrdem() {
        return ordem;
    }

    /**
     * Define: ordem da etapa na obra.
     *
     * @param ordem ordem da etapa na obra
     */
    public void setOrdem(int ordem) {
        this.ordem = ordem;
    }

    /**
     * Devolve: início previsto.
     *
     * @return início previsto
     */
    public LocalDate getDataInicioPrevista() {
        return dataInicioPrevista;
    }

    /**
     * Define: início previsto.
     *
     * @param dataInicioPrevista início previsto
     */
    public void setDataInicioPrevista(LocalDate dataInicioPrevista) {
        this.dataInicioPrevista = dataInicioPrevista;
    }

    /**
     * Devolve: fim previsto.
     *
     * @return fim previsto
     */
    public LocalDate getDataFimPrevista() {
        return dataFimPrevista;
    }

    /**
     * Define: fim previsto.
     *
     * @param dataFimPrevista fim previsto
     */
    public void setDataFimPrevista(LocalDate dataFimPrevista) {
        this.dataFimPrevista = dataFimPrevista;
    }

    /**
     * Devolve: percentual concluído (0–100).
     *
     * @return percentual concluído (0–100)
     */
    public int getPercentualConcluido() {
        return percentualConcluido;
    }

    /**
     * Define: percentual concluído (0–100).
     *
     * @param percentualConcluido percentual concluído (0–100)
     */
    public void setPercentualConcluido(int percentualConcluido) {
        this.percentualConcluido = percentualConcluido;
    }

    /**
     * Devolve: status derivado do percentual.
     *
     * @return status derivado do percentual
     */
    public StatusEtapa getStatus() {
        return status;
    }

    /**
     * Define: status derivado do percentual.
     *
     * @param status status derivado do percentual
     */
    public void setStatus(StatusEtapa status) {
        this.status = status;
    }
}
