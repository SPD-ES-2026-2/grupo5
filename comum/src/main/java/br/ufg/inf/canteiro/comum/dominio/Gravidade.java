package br.ufg.inf.canteiro.comum.dominio;

/**
 * Gravidade de uma ocorrência.
 */
public enum Gravidade {
    /** Sem impacto relevante. */
    BAIXA("Baixa"),
    /** Impacto moderado. */
    MEDIA("Média"),
    /** Impacto grave. */
    ALTA("Alta");

    private final String descricao;

    Gravidade(String descricao) {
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
