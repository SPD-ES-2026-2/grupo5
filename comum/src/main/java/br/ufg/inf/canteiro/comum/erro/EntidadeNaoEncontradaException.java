package br.ufg.inf.canteiro.comum.erro;

/**
 * O registro procurado não existe ou foi excluído logicamente.
 */
public class EntidadeNaoEncontradaException extends RuntimeException {

    private final String entidade;
    private final String id;

    /**
     * Cria a exceção.
     *
     * @param entidade nome da entidade (ex.: {@code Obra})
     * @param id       identificador procurado
     */
    public EntidadeNaoEncontradaException(String entidade, String id) {
        super(entidade + " não encontrado(a): " + id);
        this.entidade = entidade;
        this.id = id;
    }

    /**
     * Devolve o nome da entidade procurada.
     *
     * @return nome da entidade
     */
    public String getEntidade() {
        return entidade;
    }

    /**
     * Devolve o identificador procurado.
     *
     * @return identificador
     */
    public String getId() {
        return id;
    }
}
