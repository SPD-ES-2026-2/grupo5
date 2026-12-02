package br.ufg.inf.canteiro.comum.dominio;

/**
 * Situação de uma etapa, sempre derivada do percentual concluído (ver {@link RegrasEtapa#statusPara(int)}).
 */
public enum StatusEtapa {
    /** Percentual igual a 0. */
    NAO_INICIADA("Não iniciada"),
    /** Percentual entre 1 e 99. */
    EM_ANDAMENTO("Em andamento"),
    /** Percentual igual a 100. */
    CONCLUIDA("Concluída");

    private final String descricao;

    StatusEtapa(String descricao) {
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
