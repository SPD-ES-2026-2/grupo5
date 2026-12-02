package br.ufg.inf.canteiro.comum.dto;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Alvará de construção; relação 1:1 com a obra.
 *
 * @param id           identificador UUID
 * @param criadoEm     instante de criação (UTC)
 * @param atualizadoEm instante da última escrita (UTC)
 * @param excluido     exclusão lógica
 * @param obraId       obra a que pertence (no máximo um alvará ativo por obra)
 * @param numero       número do alvará (até 40, único)
 * @param orgaoEmissor órgão que emitiu (até 120)
 * @param dataEmissao  data de emissão
 * @param dataValidade data de validade ({@code > dataEmissao})
 */
public record AlvaraDTO(String id, Instant criadoEm, Instant atualizadoEm, boolean excluido,
                        String obraId, String numero, String orgaoEmissor,
                        LocalDate dataEmissao, LocalDate dataValidade)
        implements RegistroSincronizavel {
}
