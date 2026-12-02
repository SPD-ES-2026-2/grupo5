package br.ufg.inf.canteiro.desktop.sync;

/**
 * Abstração mínima do Redis usada pelo {@link PublicadorOutbox}: publicar uma mensagem num canal e verificar se
 * o servidor responde. Permite testar o publicador com um <i>fake</i>, sem Redis.
 */
public interface PublicadorRedis extends AutoCloseable {

    /**
     * Publica uma mensagem num canal ({@code PUBLISH}).
     *
     * @param canal    canal de destino (ex.: {@code crud-channel})
     * @param mensagem conteúdo (JSON do evento)
     * @return número de assinantes que receberam a mensagem
     * @throws RedisIndisponivelException se o Redis não puder ser alcançado ou não responder a tempo
     */
    long publicar(String canal, String mensagem);

    /**
     * Verifica se o Redis responde ({@code PING}). Não lança exceção.
     *
     * @return {@code true} se o servidor respondeu
     */
    boolean disponivel();

    /**
     * Libera a conexão e os recursos do cliente.
     */
    @Override
    void close();
}
