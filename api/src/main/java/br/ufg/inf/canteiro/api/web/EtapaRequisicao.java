package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Corpo de {@code POST /api/obras/{obraId}/etapas} e {@code PUT /api/etapas/{id}}. O {@code obraId} vem da
 * rota (ou da etapa já gravada) e o {@code status} é sempre derivado do percentual, por isso não são lidos.
 *
 * @param id                  UUID opcional (só na criação)
 * @param nome                nome da etapa
 * @param ordem               posição na obra
 * @param dataInicioPrevista  início previsto
 * @param dataFimPrevista     fim previsto
 * @param percentualConcluido avanço físico (ausente = 0)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EtapaRequisicao(
        @Pattern(regexp = Formatos.UUID, message = Formatos.MSG_UUID) String id,
        @NotBlank(message = Formatos.MSG_OBRIGATORIO)
        @Size(min = 3, max = 100, message = "deve ter entre 3 e 100 caracteres") String nome,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) @Min(value = 1, message = "deve ser maior ou igual a 1")
        Integer ordem,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) LocalDate dataInicioPrevista,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) LocalDate dataFimPrevista,
        @Min(value = 0, message = "deve estar entre 0 e 100") @Max(value = 100, message = "deve estar entre 0 e 100")
        Integer percentualConcluido) {

    /**
     * Converte em DTO sem carimbos de tempo nem status.
     *
     * @param obraId obra da etapa
     * @return DTO com os dados enviados
     */
    public EtapaDTO paraDTO(String obraId) {
        return new EtapaDTO(id, null, null, false, obraId, nome, ordem, dataInicioPrevista, dataFimPrevista,
                percentualConcluido == null ? 0 : percentualConcluido, null);
    }
}
