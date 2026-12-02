package br.ufg.inf.canteiro.comum.dto;

import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Etapa de uma obra (1:N).
 *
 * @param id                  identificador UUID
 * @param criadoEm            instante de criação (UTC)
 * @param atualizadoEm        instante da última escrita (UTC)
 * @param excluido            exclusão lógica
 * @param obraId              obra a que pertence
 * @param nome                nome da etapa (3–100)
 * @param ordem               posição na obra ({@code >= 1}, única entre as etapas ativas da obra)
 * @param dataInicioPrevista  início previsto (dentro do intervalo da obra)
 * @param dataFimPrevista     fim previsto ({@code >= dataInicioPrevista} e {@code <= obra.dataPrevistaFim})
 * @param percentualConcluido avanço físico, 0–100
 * @param status              derivado do percentual (ver {@code RegrasEtapa.statusPara})
 */
public record EtapaDTO(String id, Instant criadoEm, Instant atualizadoEm, boolean excluido,
                       String obraId, String nome, int ordem,
                       LocalDate dataInicioPrevista, LocalDate dataFimPrevista,
                       int percentualConcluido, StatusEtapa status)
        implements RegistroSincronizavel {
}
