/**
 * Integrador de entidades: processo separado que assina o canal {@code crud-channel} do Redis e aplica cada evento
 * no banco oposto à origem (SQLite do canteiro ↔ MongoDB do escritório).
 *
 * <p>Fluxo: {@link br.ufg.inf.canteiro.integrador.RedisListenerServer} recebe a mensagem →
 * {@link br.ufg.inf.canteiro.integrador.Integrador} a enfileira na sua única thread →
 * {@link br.ufg.inf.canteiro.integrador.ProcessadorSincronizacao} descarta repetidos (idempotência), entrega ao
 * {@link br.ufg.inf.canteiro.comum.sincronizacao.Aplicador} do destino e, se falhar, agenda nova tentativa
 * ({@link br.ufg.inf.canteiro.integrador.FilaReprocessamentoRedis}) ou envia para as mensagens mortas. Os
 * aplicadores são descobertos no classpath por {@link br.ufg.inf.canteiro.integrador.CarregadorAplicadores}.</p>
 */
package br.ufg.inf.canteiro.integrador;
