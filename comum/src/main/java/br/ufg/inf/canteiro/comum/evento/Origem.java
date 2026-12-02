package br.ufg.inf.canteiro.comum.evento;

/**
 * Banco onde a escrita aconteceu (campo {@code source}). O integrador aplica o evento no banco oposto.
 */
public enum Origem {
    /** Desktop do canteiro: SQLite via ORM. */
    BD1,
    /** API do escritório: MongoDB via ODM. */
    BD2;

    /**
     * Devolve o banco oposto, onde o evento deve ser aplicado.
     *
     * @return {@code BD2} para {@code BD1} e vice-versa
     */
    public Origem oposta() {
        return this == BD1 ? BD2 : BD1;
    }
}
