package br.ufg.inf.canteiro.comum.dominio;

/**
 * Unidade de medida de um material.
 */
public enum Unidade {
    /** Unidade (peça). */
    UN("un"),
    /** Quilograma. */
    KG("kg"),
    /** Metro linear. */
    M("m"),
    /** Metro quadrado. */
    M2("m²"),
    /** Metro cúbico. */
    M3("m³"),
    /** Saco. */
    SACO("saco"),
    /** Litro. */
    L("L");

    private final String simbolo;

    Unidade(String simbolo) {
        this.simbolo = simbolo;
    }

    /**
     * Devolve o símbolo para exibição ao usuário.
     *
     * @return símbolo da unidade (ex.: {@code m²})
     */
    public String simbolo() {
        return simbolo;
    }
}
