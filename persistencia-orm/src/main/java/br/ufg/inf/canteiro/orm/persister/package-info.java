/**
 * Conversores de tipo (<i>persisters</i>) do ORMLite para os tipos {@code java.time}.
 *
 * <p>O ORMLite 6.1 não tem tipos nativos para {@link java.time.Instant} nem {@link java.time.LocalDate}
 * (só {@code java.util.Date} e afins). Estes persisters gravam os dois como texto ISO-8601, que é legível no
 * DB Browser for SQLite e ordena corretamente por comparação de texto.</p>
 */
package br.ufg.inf.canteiro.orm.persister;
