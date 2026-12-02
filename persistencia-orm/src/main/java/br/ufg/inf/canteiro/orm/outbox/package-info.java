/**
 * Padrão <i>Transactional Outbox</i> do lado SQLite.
 *
 * <p>{@link br.ufg.inf.canteiro.orm.outbox.GravadorOutbox} grava, na mesma transação da escrita da entidade, um
 * {@link br.ufg.inf.canteiro.orm.modelo.RegistroOutbox} com o {@code EventoSincronizacao} serializado.
 * {@link br.ufg.inf.canteiro.orm.outbox.RepositorioOutbox} oferece ao {@code PublicadorOutbox} do desktop o que
 * ele precisa: listar pendentes em ordem, marcar como publicado, contar falhas e pendências.</p>
 */
package br.ufg.inf.canteiro.orm.outbox;
