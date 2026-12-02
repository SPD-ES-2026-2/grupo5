package br.ufg.inf.canteiro.comum.dominio;

/**
 * Unidades federativas do Brasil (26 estados e o Distrito Federal).
 */
public enum Uf {
    /** Acre. */ AC,
    /** Alagoas. */ AL,
    /** Amapá. */ AP,
    /** Amazonas. */ AM,
    /** Bahia. */ BA,
    /** Ceará. */ CE,
    /** Distrito Federal. */ DF,
    /** Espírito Santo. */ ES,
    /** Goiás. */ GO,
    /** Maranhão. */ MA,
    /** Mato Grosso. */ MT,
    /** Mato Grosso do Sul. */ MS,
    /** Minas Gerais. */ MG,
    /** Pará. */ PA,
    /** Paraíba. */ PB,
    /** Paraná. */ PR,
    /** Pernambuco. */ PE,
    /** Piauí. */ PI,
    /** Rio de Janeiro. */ RJ,
    /** Rio Grande do Norte. */ RN,
    /** Rio Grande do Sul. */ RS,
    /** Rondônia. */ RO,
    /** Roraima. */ RR,
    /** Santa Catarina. */ SC,
    /** São Paulo. */ SP,
    /** Sergipe. */ SE,
    /** Tocantins. */ TO;

    /**
     * Indica se o texto é a sigla de uma UF, exatamente em duas letras maiúsculas.
     *
     * @param sigla texto a verificar (pode ser nulo)
     * @return {@code true} se for uma UF válida
     */
    public static boolean valida(String sigla) {
        if (sigla == null || !sigla.matches("[A-Z]{2}")) {
            return false;
        }
        for (Uf uf : values()) {
            if (uf.name().equals(sigla)) {
                return true;
            }
        }
        return false;
    }
}
