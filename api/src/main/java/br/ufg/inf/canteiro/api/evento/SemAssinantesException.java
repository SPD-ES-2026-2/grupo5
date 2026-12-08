package br.ufg.inf.canteiro.api.evento;

/**
 * O Redis aceitou a publicação, mas ninguém assina o canal: o integrador está fora do ar e a mensagem se perderia
 * (o Pub/Sub não guarda mensagens). Tratada como falha de publicação, o evento fica no outbox até o integrador
 * voltar.
 */
public class SemAssinantesException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Cria a exceção.
     *
     * @param canal canal sem assinantes
     */
    public SemAssinantesException(String canal) {
        super("Nenhum assinante no canal " + canal + " (integrador fora do ar?)");
    }
}
