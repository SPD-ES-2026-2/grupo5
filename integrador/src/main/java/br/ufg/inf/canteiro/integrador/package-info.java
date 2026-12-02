/**
 * Integrador de entidades: processo separado que assina o canal {@code crud-channel} do Redis.
 *
 * <p>Etapa 1 (paridade com o tutorial da disciplina): recebe cada evento, desserializa o
 * {@link br.ufg.inf.canteiro.comum.evento.EventoSincronizacao} e registra no log. Etapa 2: idempotência,
 * "última escrita vence", transformação relacional ↔ documental, aplicação no banco oposto e reprocessamento.</p>
 */
package br.ufg.inf.canteiro.integrador;
