package br.ufg.inf.canteiro.api.documento;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Funcionário (coleção {@code funcionarios}); {@code cpf} tem índice único parcial entre os não excluídos.
 */
@Document("funcionarios")
public class FuncionarioDocumento extends DocumentoBase {

    private String nome;
    private String cpf;
    private Funcao funcao;
    private String telefone;
    private boolean ativo;

    /**
     * Construtor vazio exigido pelo Spring Data.
     */
    public FuncionarioDocumento() {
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
     * Devolve: CPF sem máscara.
     *
     * @return CPF sem máscara
     */
    public String getCpf() {
        return cpf;
    }

    /**
     * Define: CPF sem máscara.
     *
     * @param cpf CPF sem máscara
     */
    public void setCpf(String cpf) {
        this.cpf = cpf;
    }

    /**
     * Devolve: função cadastral.
     *
     * @return função cadastral
     */
    public Funcao getFuncao() {
        return funcao;
    }

    /**
     * Define: função cadastral.
     *
     * @param funcao função cadastral
     */
    public void setFuncao(Funcao funcao) {
        this.funcao = funcao;
    }

    /**
     * Devolve: telefone sem máscara (opcional).
     *
     * @return telefone sem máscara (opcional)
     */
    public String getTelefone() {
        return telefone;
    }

    /**
     * Define: telefone sem máscara (opcional).
     *
     * @param telefone telefone sem máscara (opcional)
     */
    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    /**
     * Devolve: se pode receber novas alocações.
     *
     * @return se pode receber novas alocações
     */
    public boolean isAtivo() {
        return ativo;
    }

    /**
     * Define: se pode receber novas alocações.
     *
     * @param ativo se pode receber novas alocações
     */
    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }
}
