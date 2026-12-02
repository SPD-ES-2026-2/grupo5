package br.ufg.inf.canteiro.api.documento;

import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

/**
 * Obra (coleção {@code obras}). O alvará fica embutido em {@link #getAlvara()}; etapas e alocações
 * ficam em coleções próprias, referenciando a obra por {@code obraId}.
 */
@Document("obras")
public class ObraDocumento extends DocumentoBase {

    private String nome;
    private String endereco;
    private String cidade;
    private String uf;
    private String responsavelTecnico;
    private LocalDate dataInicio;
    private LocalDate dataPrevistaFim;
    private StatusObra status;
    private AlvaraEmbutido alvara;

    /**
     * Construtor vazio exigido pelo Spring Data.
     */
    public ObraDocumento() {
        // sem estado inicial
    }

    /**
     * Devolve: nome da obra.
     *
     * @return nome da obra
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define: nome da obra.
     *
     * @param nome nome da obra
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Devolve: endereço.
     *
     * @return endereço
     */
    public String getEndereco() {
        return endereco;
    }

    /**
     * Define: endereço.
     *
     * @param endereco endereço
     */
    public void setEndereco(String endereco) {
        this.endereco = endereco;
    }

    /**
     * Devolve: cidade.
     *
     * @return cidade
     */
    public String getCidade() {
        return cidade;
    }

    /**
     * Define: cidade.
     *
     * @param cidade cidade
     */
    public void setCidade(String cidade) {
        this.cidade = cidade;
    }

    /**
     * Devolve: sigla da UF.
     *
     * @return sigla da UF
     */
    public String getUf() {
        return uf;
    }

    /**
     * Define: sigla da UF.
     *
     * @param uf sigla da UF
     */
    public void setUf(String uf) {
        this.uf = uf;
    }

    /**
     * Devolve: responsável técnico (opcional).
     *
     * @return responsável técnico (opcional)
     */
    public String getResponsavelTecnico() {
        return responsavelTecnico;
    }

    /**
     * Define: responsável técnico (opcional).
     *
     * @param responsavelTecnico responsável técnico (opcional)
     */
    public void setResponsavelTecnico(String responsavelTecnico) {
        this.responsavelTecnico = responsavelTecnico;
    }

    /**
     * Devolve: data de início.
     *
     * @return data de início
     */
    public LocalDate getDataInicio() {
        return dataInicio;
    }

    /**
     * Define: data de início.
     *
     * @param dataInicio data de início
     */
    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }

    /**
     * Devolve: data prevista de término.
     *
     * @return data prevista de término
     */
    public LocalDate getDataPrevistaFim() {
        return dataPrevistaFim;
    }

    /**
     * Define: data prevista de término.
     *
     * @param dataPrevistaFim data prevista de término
     */
    public void setDataPrevistaFim(LocalDate dataPrevistaFim) {
        this.dataPrevistaFim = dataPrevistaFim;
    }

    /**
     * Devolve: status da obra.
     *
     * @return status da obra
     */
    public StatusObra getStatus() {
        return status;
    }

    /**
     * Define: status da obra.
     *
     * @param status status da obra
     */
    public void setStatus(StatusObra status) {
        this.status = status;
    }

    /**
     * Devolve: alvará embutido (1:1); {@code null} se a obra nunca teve alvará.
     *
     * @return alvará embutido (1:1); {@code null} se a obra nunca teve alvará
     */
    public AlvaraEmbutido getAlvara() {
        return alvara;
    }

    /**
     * Define: alvará embutido (1:1); {@code null} se a obra nunca teve alvará.
     *
     * @param alvara alvará embutido (1:1); {@code null} se a obra nunca teve alvará
     */
    public void setAlvara(AlvaraEmbutido alvara) {
        this.alvara = alvara;
    }
}
