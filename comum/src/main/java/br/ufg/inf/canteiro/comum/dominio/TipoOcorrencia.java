package br.ufg.inf.canteiro.comum.dominio;

/**
 * Tipo de ocorrência registrada no diário de obra.
 */
public enum TipoOcorrencia {
    /** Chuva que afetou o trabalho. */
    CHUVA("Chuva"),
    /** Material não entregue no prazo. */
    ATRASO_MATERIAL("Atraso de material"),
    /** Equipe incompleta. */
    FALTA_MAO_DE_OBRA("Falta de mão de obra"),
    /** Acidente de trabalho (exige gravidade média ou alta). */
    ACIDENTE("Acidente"),
    /** Vistoria de órgão público, cliente ou engenheiro. */
    VISTORIA("Vistoria"),
    /** Qualquer outro fato relevante. */
    OUTRO("Outro");

    private final String descricao;

    TipoOcorrencia(String descricao) {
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
