package br.ufg.inf.canteiro.comum.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Consumo de um material numa etapa: entidade associativa da relação N:M Material–Etapa.
 *
 * @param id                  identificador UUID
 * @param criadoEm            instante de criação (UTC)
 * @param atualizadoEm        instante da última escrita (UTC)
 * @param excluido            exclusão lógica
 * @param materialId          material consumido
 * @param etapaId             etapa em que foi consumido
 * @param data                data do consumo (não futura)
 * @param quantidade          quantidade ({@code > 0}, até 3 casas)
 * @param custoUnitarioNaData cópia do custo unitário do material no momento do lançamento
 */
public record ConsumoDTO(String id, Instant criadoEm, Instant atualizadoEm, boolean excluido,
                         String materialId, String etapaId, LocalDate data,
                         BigDecimal quantidade, BigDecimal custoUnitarioNaData)
        implements RegistroSincronizavel {
}
