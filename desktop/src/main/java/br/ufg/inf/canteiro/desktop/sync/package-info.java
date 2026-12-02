/**
 * Sincronização do lado do canteiro na etapa 1: o {@link br.ufg.inf.canteiro.desktop.sync.PublicadorOutbox} lê os
 * eventos pendentes do outbox SQLite e os publica no canal {@code crud-channel} do Redis por meio de um
 * {@link br.ufg.inf.canteiro.desktop.sync.PublicadorRedis} (Lettuce em produção, um <i>fake</i> nos testes).
 */
package br.ufg.inf.canteiro.desktop.sync;
