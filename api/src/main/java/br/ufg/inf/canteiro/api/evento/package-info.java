/**
 * Publicação dos eventos de sincronização no Redis (canal {@code crud-channel}, cliente Lettuce) e o outbox
 * no MongoDB, que guarda os eventos cuja publicação falhou para reenvio periódico.
 */
package br.ufg.inf.canteiro.api.evento;
