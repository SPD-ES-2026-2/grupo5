package br.ufg.inf.canteiro.comum.sincronizacao;

/**
 * Falha ao aplicar um evento no banco de destino.
 *
 * <p>Uma falha <b>recuperável</b> pode dar certo mais tarde (banco fora do ar, registro pai que ainda não chegou,
 * conflito de unicidade que outro evento vai desfazer) e o integrador agenda nova tentativa. Uma falha
 * <b>definitiva</b> (dados que nunca serão aceitos) vai direto para a fila de mensagens mortas.</p>
 */
public class FalhaAplicacaoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final boolean recuperavel;

    /**
     * Cria a falha.
     *
     * @param mensagem    descrição do problema
     * @param recuperavel {@code true} se vale tentar de novo mais tarde
     * @param causa       exceção original (pode ser {@code null})
     */
    public FalhaAplicacaoException(String mensagem, boolean recuperavel, Throwable causa) {
        super(mensagem, causa);
        this.recuperavel = recuperavel;
    }

    /**
     * Cria uma falha que vale tentar de novo.
     *
     * @param mensagem descrição do problema
     * @param causa    exceção original (pode ser {@code null})
     * @return a falha
     */
    public static FalhaAplicacaoException recuperavel(String mensagem, Throwable causa) {
        return new FalhaAplicacaoException(mensagem, true, causa);
    }

    /**
     * Cria uma falha que não adianta repetir.
     *
     * @param mensagem descrição do problema
     * @param causa    exceção original (pode ser {@code null})
     * @return a falha
     */
    public static FalhaAplicacaoException definitiva(String mensagem, Throwable causa) {
        return new FalhaAplicacaoException(mensagem, false, causa);
    }

    /**
     * Indica se o integrador deve tentar de novo.
     *
     * @return {@code true} se a falha for recuperável
     */
    public boolean isRecuperavel() {
        return recuperavel;
    }
}
