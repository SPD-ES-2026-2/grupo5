package br.ufg.inf.canteiro.api.documento;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

/**
 * Alocação de funcionário em obra (coleção {@code alocacoes}): lado documental da relação N:M,
 * com referências {@code funcionarioId} e {@code obraId}.
 */
@Document("alocacoes")
public class AlocacaoDocumento extends DocumentoBase {

    private String funcionarioId;
    private String obraId;
    private Funcao funcaoNaObra;
    private LocalDate dataInicio;
    private LocalDate dataFim;

    /**
     * Construtor vazio exigido pelo Spring Data.
     */
    public AlocacaoDocumento() {
        // sem estado inicial
    }

    /**
     * Devolve: id do funcionário.
     *
     * @return id do funcionário
     */
    public String getFuncionarioId() {
        return funcionarioId;
    }

    /**
     * Define: id do funcionário.
     *
     * @param funcionarioId id do funcionário
     */
    public void setFuncionarioId(String funcionarioId) {
        this.funcionarioId = funcionarioId;
    }

    /**
     * Devolve: id da obra.
     *
     * @return id da obra
     */
    public String getObraId() {
        return obraId;
    }

    /**
     * Define: id da obra.
     *
     * @param obraId id da obra
     */
    public void setObraId(String obraId) {
        this.obraId = obraId;
    }

    /**
     * Devolve: função exercida na obra.
     *
     * @return função exercida na obra
     */
    public Funcao getFuncaoNaObra() {
        return funcaoNaObra;
    }

    /**
     * Define: função exercida na obra.
     *
     * @param funcaoNaObra função exercida na obra
     */
    public void setFuncaoNaObra(Funcao funcaoNaObra) {
        this.funcaoNaObra = funcaoNaObra;
    }

    /**
     * Devolve: início da alocação.
     *
     * @return início da alocação
     */
    public LocalDate getDataInicio() {
        return dataInicio;
    }

    /**
     * Define: início da alocação.
     *
     * @param dataInicio início da alocação
     */
    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }

    /**
     * Devolve: fim da alocação; {@code null} = em aberto.
     *
     * @return fim da alocação; {@code null} = em aberto
     */
    public LocalDate getDataFim() {
        return dataFim;
    }

    /**
     * Define: fim da alocação; {@code null} = em aberto.
     *
     * @param dataFim fim da alocação; {@code null} = em aberto
     */
    public void setDataFim(LocalDate dataFim) {
        this.dataFim = dataFim;
    }
}
