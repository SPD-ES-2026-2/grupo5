package br.ufg.inf.canteiro.desktop.sync;

import java.time.Instant;

/**
 * Situação da sincronização exibida na barra de status.
 *
 * @param pendentes     eventos do outbox ainda não publicados
 * @param redisOnline   {@code true} se o Redis respondeu na última rodada
 * @param ultimaRodada  instante da última rodada do publicador (nulo se ainda não rodou)
 * @param publicadosNaUltimaRodada eventos publicados na última rodada
 */
public record StatusSincronizacao(long pendentes, boolean redisOnline, Instant ultimaRodada,
                                  int publicadosNaUltimaRodada) {
}
