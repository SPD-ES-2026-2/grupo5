package br.ufg.inf.canteiro.comum.dto;

import br.ufg.inf.canteiro.comum.dominio.Unidade;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Material de construção.
 *
 * @param id            identificador UUID
 * @param criadoEm      instante de criação (UTC)
 * @param atualizadoEm  instante da última escrita (UTC)
 * @param excluido      exclusão lógica
 * @param nome          nome (2–100); único junto com a unidade
 * @param unidade       unidade de medida
 * @param custoUnitario custo atual por unidade ({@code >= 0}, até 2 casas)
 */
public record MaterialDTO(String id, Instant criadoEm, Instant atualizadoEm, boolean excluido,
                          String nome, Unidade unidade, BigDecimal custoUnitario)
        implements RegistroSincronizavel {
}
