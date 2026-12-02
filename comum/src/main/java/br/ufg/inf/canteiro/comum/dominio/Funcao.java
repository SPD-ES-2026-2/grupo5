package br.ufg.inf.canteiro.comum.dominio;

/**
 * Função de um funcionário (cadastral ou exercida numa obra).
 */
public enum Funcao {
    /** Mestre de obras. */
    MESTRE_DE_OBRAS("Mestre de obras"),
    /** Pedreiro. */
    PEDREIRO("Pedreiro"),
    /** Servente. */
    SERVENTE("Servente"),
    /** Eletricista. */
    ELETRICISTA("Eletricista"),
    /** Encanador. */
    ENCANADOR("Encanador"),
    /** Carpinteiro. */
    CARPINTEIRO("Carpinteiro"),
    /** Engenheiro. */
    ENGENHEIRO("Engenheiro"),
    /** Outra função. */
    OUTRO("Outro");

    private final String descricao;

    Funcao(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Devolve o texto para exibição ao usuário.
     *
     * @return descrição em português
     */
    public String descricao() {
        return descricao;
    }
}
