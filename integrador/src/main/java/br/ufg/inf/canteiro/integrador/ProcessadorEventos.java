package br.ufg.inf.canteiro.integrador;

/**
 * Trata cada mensagem recebida do canal de sincronização.
 *
 * <p>Na etapa 1 a única implementação é {@link RegistradorEventos}; na etapa 2 entra o processador que aplica o
 * evento no banco oposto à origem.</p>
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
