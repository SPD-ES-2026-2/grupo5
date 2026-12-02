/**
 * Contrato de eventos de sincronização publicados no Redis (canal {@code crud-channel}).
 *
 * <p>O formato segue o {@code CrudOperation} do tutorial da disciplina ({@code entity}, {@code operation},
 * {@code source}, {@code data}, {@code timestamp}), estendido com {@code eventId} (idempotência) e
 * {@code schemaVersion} (evolução do contrato).</p>
 */
package br.ufg.inf.canteiro.comum.evento;
