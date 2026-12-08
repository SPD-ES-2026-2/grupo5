package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.json.GsonFactory;

import java.util.Objects;

/**
 * Evento à espera de nova tentativa, guardado na fila de reprocessamento.
 *
 * @param mensagem   JSON do evento, exatamente como chegou do canal
 * @param falhas     tentativas que já falharam
 * @param ultimoErro mensagem da última falha
 */
public record ItemReprocessamento(String mensagem, int falhas, String ultimoErro) {

    /**
     * Valida os campos.
     *
     * @param mensagem   JSON do evento
     * @param falhas     tentativas que já falharam
     * @param ultimoErro mensagem da última falha
     */
    public ItemReprocessamento {
        Objects.requireNonNull(mensagem, "mensagem");
        if (falhas < 0) {
            throw new IllegalArgumentException("falhas negativo: " + falhas);
        }
    }

    /**
     * Serializa o item para guardar no Redis.
     *
     * @return JSON do item
     */
    public String paraJson() {
        return GsonFactory.padrao().toJson(this);
    }

    /**
     * Lê um item guardado no Redis.
     *
     * @param json JSON do item
     * @return item
     */
    public static ItemReprocessamento deJson(String json) {
        return GsonFactory.padrao().fromJson(json, ItemReprocessamento.class);
    }
}
