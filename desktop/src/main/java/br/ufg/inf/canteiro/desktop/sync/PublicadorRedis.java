package br.ufg.inf.canteiro.desktop.sync;

/**
 * Abstração mínima do Redis usada pelo {@link PublicadorOutbox}: publicar uma mensagem num canal, contar os
 * assinantes de um canal e verificar se o servidor responde. Permite testar o publicador com um <i>fake</i>, sem Redis.
 */
public interface PublicadorRedis extends AutoCloseable {

    /**
     * Publica uma mensagem num canal ({@code PUBLISH}).
     *
     * @param canal    canal de destino (ex.: {@code crud-channel})
     * @param mensagem conteúdo (JSON do evento)
     * @return número de assinantes que receberam a mensagem ({@code 0} quando ninguém escuta o canal, ou seja,
     *         o integrador está fora do ar)
     * @throws RedisIndisponivelException se o Redis não puder ser alcançado ou não responder a tempo
     */
    long publicar(String canal, String mensagem);

    /**
     * Quantidade de assinantes de um canal ({@code PUBSUB NUMSUB}), usada para saber se o integrador está
     * escutando mesmo quando não há nada a publicar.
     *
     * @param canal canal consultado
     * @return número de assinantes
     * @throws RedisIndisponivelException se o Redis não puder ser alcançado ou não responder a tempo
     */
    long assinantes(String canal);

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
