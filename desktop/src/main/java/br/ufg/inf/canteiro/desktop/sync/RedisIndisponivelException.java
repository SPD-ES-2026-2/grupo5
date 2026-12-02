package br.ufg.inf.canteiro.desktop.sync;

/**
 * Falha de comunicação com o Redis (servidor fora do ar, recusa de conexão, tempo esgotado).
 */
public class RedisIndisponivelException extends RuntimeException {

    /**
     * Cria a exceção.
     *
     * @param mensagem descrição da falha
     * @param causa    exceção original
     */
    public RedisIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
