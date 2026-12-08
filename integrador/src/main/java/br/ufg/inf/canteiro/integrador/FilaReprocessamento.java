package br.ufg.inf.canteiro.integrador;

import java.time.Instant;
import java.util.List;

/**
 * Guarda os eventos que falharam: os que ainda serão tentados de novo e as mensagens mortas.
 */
public interface FilaReprocessamento {

    /**
     * Agenda nova tentativa de um evento.
     *
     * @param item    evento e quantas vezes já falhou
     * @param quando  instante a partir do qual o evento pode ser tentado de novo
     */
    void agendar(ItemReprocessamento item, Instant quando);

    /**
     * Retira da fila os eventos cuja hora de nova tentativa já chegou. Cada item é entregue a um único chamador.
     *
     * @param agora  instante atual
     * @param limite quantidade máxima de itens
     * @return itens vencidos, do mais antigo para o mais novo
     */
    List<ItemReprocessamento> retirarVencidos(Instant agora, int limite);

    /**
     * Quantidade de eventos à espera de nova tentativa.
     *
     * @return tamanho da fila de reprocessamento
     */
    long pendentes();

    /**
     * Guarda um evento na fila de mensagens mortas.
     *
     * @param mensagem evento e motivo
     */
    void registrarMorta(MensagemMorta mensagem);

    /**
     * Lista as mensagens mortas, da mais nova para a mais antiga.
     *
     * @return mensagens mortas
     */
    List<MensagemMorta> listarMortas();

    /**
     * Devolve todas as mensagens mortas para a fila de reprocessamento, com a contagem de falhas zerada.
     *
     * @param agora instante da nova tentativa
     * @return quantidade de mensagens devolvidas
     */
    int reenviarMortas(Instant agora);
}
