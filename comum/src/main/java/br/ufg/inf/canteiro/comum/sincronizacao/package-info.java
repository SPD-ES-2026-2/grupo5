/**
 * Contrato entre o integrador e os bancos de destino da sincronização (etapa 2).
 *
 * <p>O integrador recebe cada {@link br.ufg.inf.canteiro.comum.evento.EventoSincronizacao} e o entrega ao
 * {@link br.ufg.inf.canteiro.comum.sincronizacao.Aplicador} do banco oposto à origem. Cada banco fornece o seu
 * aplicador por meio de um {@link br.ufg.inf.canteiro.comum.sincronizacao.ProvedorAplicador}, descoberto pelo
 * {@link java.util.ServiceLoader}: o integrador não conhece as implementações em tempo de compilação, e um novo
 * banco de destino entra no sistema só por estar no classpath.</p>
 */
package br.ufg.inf.canteiro.comum.sincronizacao;
