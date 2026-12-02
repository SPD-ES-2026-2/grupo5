/**
 * Enumerações e regras de domínio puras (sem estado e sem acesso a banco).
 *
 * <p>Cada classe {@code Regras*} recebe DTOs, devolve um resultado ou lança uma exceção de
 * {@link br.ufg.inf.canteiro.comum.erro}. Datas "hoje" e instantes "agora" entram sempre como parâmetro,
 * para que os testes sejam determinísticos.</p>
 */
package br.ufg.inf.canteiro.comum.dominio;
