/**
 * Repositórios das entidades sincronizáveis: CRUD com exclusão lógica, validação pelas regras de {@code comum},
 * cascata lógica, outbox transacional e {@code aplicarRemoto} ("última escrita vence") para o integrador.
 *
 * <p>Ponto de entrada: {@link br.ufg.inf.canteiro.orm.repositorio.Repositorios}, que cria e liga os 8 repositórios
 * e o repositório do outbox a partir de um {@link br.ufg.inf.canteiro.orm.Banco}. Os repositórios são os guardiões
 * das invariantes do lado desktop: toda escrita passa por eles e é validada antes de chegar ao banco.</p>
 */
package br.ufg.inf.canteiro.orm.repositorio;
