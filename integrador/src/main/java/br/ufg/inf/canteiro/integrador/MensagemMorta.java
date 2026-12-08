package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.json.GsonFactory;

import java.time.Instant;
import java.util.Objects;

/**
 * Evento que não pôde ser aplicado e foi para a fila de mensagens mortas, para inspeção manual.
 *
 * @param mensagem     JSON do evento (ou o texto recebido, se nem era um evento válido)
 * @param falhas       tentativas que falharam
 * @param erro         motivo da última falha
 * @param registradaEm instante em que foi para a fila
 */
public record MensagemMorta(String mensagem, int falhas, String erro, Instant registradaEm) {

    /**
     * Valida os campos.
     *
     * @param mensagem     JSON do evento
     * @param falhas       tentativas que falharam
     * @param erro         motivo da última falha
     * @param registradaEm instante em que foi para a fila
     */
    public MensagemMorta {
        Objects.requireNonNull(mensagem, "mensagem");
        Objects.requireNonNull(registradaEm, "registradaEm");
    }

    /**
     * Serializa a mensagem para guardar no Redis.
     *
     * @return JSON da mensagem morta
     */
    public String paraJson() {
        return GsonFactory.padrao().toJson(this);
    }

    /**
     * Lê uma mensagem morta guardada no Redis.
     *
     * @param json JSON da mensagem morta
     * @return mensagem morta
     */
    public static MensagemMorta deJson(String json) {
        return GsonFactory.padrao().fromJson(json, MensagemMorta.class);
    }
}
