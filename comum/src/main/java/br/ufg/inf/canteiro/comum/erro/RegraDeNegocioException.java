package br.ufg.inf.canteiro.comum.erro;

/**
 * Uma regra de negócio foi violada (ex.: transição de status inválida, alocação sobreposta, registro duplicado).
 */
public class RegraDeNegocioException extends RuntimeException {

    /**
     * Cria a exceção.
     *
     * @param mensagem explicação para o usuário final, em português
     */
    public RegraDeNegocioException(String mensagem) {
        super(mensagem);
    }
}
