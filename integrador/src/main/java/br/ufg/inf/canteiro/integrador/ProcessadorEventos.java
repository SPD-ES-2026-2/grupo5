package br.ufg.inf.canteiro.integrador;

/**
 * Trata cada mensagem recebida do canal de sincronização.
 *
 * <p>A implementação principal é o {@link ProcessadorSincronizacao}, entregue ao {@link RedisListenerServer} por
 * meio do {@link Integrador#receptor()}.</p>
 */
@FunctionalInterface
public interface ProcessadorEventos {

    /**
     * Processa uma mensagem recebida. Não deve lançar exceção: falhas são tratadas e registradas internamente,
     * para não derrubar a assinatura.
     *
     * @param canal    canal em que a mensagem chegou
     * @param mensagem conteúdo recebido (JSON do evento)
     */
    void processar(String canal, String mensagem);
}
