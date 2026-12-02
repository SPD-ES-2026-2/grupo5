package br.ufg.inf.canteiro.comum.dominio;

/**
 * Situação de um alvará numa data. Calculada por {@link RegrasAlvara#situacao}, nunca persistida.
 */
public enum SituacaoAlvara {
    /** Válido e com mais de 30 dias até o vencimento. */
    VIGENTE("Vigente"),
    /** Válido, mas vence em 30 dias ou menos. */
    A_VENCER("A vencer"),
    /** Data de validade já passou. */
    VENCIDO("Vencido"),
    /** A obra não tem alvará ativo. */
    SEM_ALVARA("Sem alvará");

    private final String descricao;

    SituacaoAlvara(String descricao) {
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
