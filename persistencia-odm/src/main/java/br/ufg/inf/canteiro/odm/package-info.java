/**
 * Persistência documental (ODM) usada pelo integrador: grava no MongoDB do escritório, pelo driver oficial, o que
 * vem do canteiro, no mesmo formato de documento que a API grava com o Spring Data.
 *
 * <p>{@link br.ufg.inf.canteiro.odm.ConversorDocumentos} faz a transformação relacional → documental (inclusive o
 * alvará, que no SQLite é tabela e no MongoDB é subdocumento da obra) e
 * {@link br.ufg.inf.canteiro.odm.AplicadorMongo} aplica com "última escrita vence".</p>
 */
package br.ufg.inf.canteiro.odm;
