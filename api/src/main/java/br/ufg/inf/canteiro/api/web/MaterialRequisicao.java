package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Corpo de {@code POST /api/materiais} e {@code PUT /api/materiais/{id}}.
 *
 * @param id            UUID opcional (só na criação)
 * @param nome          nome
 * @param unidade       unidade de medida
 * @param custoUnitario custo por unidade (número JSON, até 2 casas)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MaterialRequisicao(
        @Pattern(regexp = Formatos.UUID, message = Formatos.MSG_UUID) String id,
        @NotBlank(message = Formatos.MSG_OBRIGATORIO)
        @Size(min = 2, max = 100, message = "deve ter entre 2 e 100 caracteres") String nome,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) Unidade unidade,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) @PositiveOrZero(message = "não pode ser negativo")
        BigDecimal custoUnitario) {

    /**
     * Converte em DTO sem carimbos de tempo.
     *
     * @return DTO com os dados enviados
     */
    public MaterialDTO paraDTO() {
        return new MaterialDTO(id, null, null, false, nome, unidade, custoUnitario);
    }
}
