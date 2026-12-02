/**
 * Persistência local do canteiro: mapeamento objeto-relacional com ORMLite sobre SQLite.
 *
 * <p>{@link br.ufg.inf.canteiro.orm.Banco} abre o arquivo SQLite (PRAGMAs, tabelas e índices únicos parciais) e
 * oferece transações. Os subpacotes trazem as entidades anotadas ({@code modelo}), os conversores de tipos
 * ({@code persister}), os mappers entidade ↔ DTO ({@code mapper}), os repositórios ({@code repositorio}) e o
 * <i>Transactional Outbox</i> ({@code outbox}). O ponto de entrada para o desktop e o integrador é
 * {@link br.ufg.inf.canteiro.orm.repositorio.Repositorios}.</p>
 */
package br.ufg.inf.canteiro.orm;
