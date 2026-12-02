package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Corpo de {@code POST /api/etapas/{etapaId}/consumos} e {@code PUT /api/consumos/{id}}. O
 * {@code custoUnitarioNaData} não é lido: o servidor copia o custo do material.
 *
 * @param id         UUID opcional (só na criação)
 * @param materialId material consumido
 * @param data       data do consumo (não futura)
 * @param quantidade quantidade (número JSON, até 3 casas)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ConsumoRequisicao(
        @Pattern(regexp = Formatos.UUID, message = Formatos.MSG_UUID) String id,
        @NotNull(message = Formatos.MSG_OBRIGATORIO)
        @Pattern(regexp = Formatos.UUID, message = Formatos.MSG_UUID) String materialId,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) LocalDate data,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) @Positive(message = "deve ser maior que zero")
        BigDecimal quantidade) {

    /**
     * Converte em DTO sem carimbos de tempo nem custo.
     *
     * @param etapaId etapa do consumo
     * @return DTO com os dados enviados
     */
    public ConsumoDTO paraDTO(String etapaId) {
        return new ConsumoDTO(id, null, null, false, materialId, etapaId, data, quantidade, null);
    }
}
