package br.ufg.inf.canteiro.api.evento;

/**
 * Canal de mensagens onde os eventos de sincronização são publicados (no sistema real, o Redis Pub/Sub).
 *
 * <p>Existe como interface para que o {@link PublicadorEventos} possa ser testado sem Redis.</p>
 */
@FunctionalInterface
public interface CanalPublicacao {

    /**
     * Publica uma mensagem no canal.
     *
     * @param canal    nome do canal (ex.: {@code crud-channel})
     * @param mensagem texto a publicar (o JSON do evento)
     * @throws RuntimeException se a publicação falhar (Redis fora do ar, tempo esgotado, nenhum assinante etc.)
     */
    void publicar(String canal, String mensagem);
}
