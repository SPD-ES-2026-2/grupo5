package br.ufg.inf.canteiro.comum.dominio;

/**
 * Situação de uma obra. As transições permitidas estão em {@link RegrasObra#transicaoPermitida}.
 */
public enum StatusObra {
    /** Cadastrada, ainda não iniciada (valor padrão). */
    PLANEJADA("Planejada"),
    /** Em execução. */
    EM_ANDAMENTO("Em andamento"),
    /** Interrompida temporariamente. */
    PARALISADA("Paralisada"),
    /** Encerrada; exige todas as etapas concluídas. */
    CONCLUIDA("Concluída");

    private final String descricao;

    StatusObra(String descricao) {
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
