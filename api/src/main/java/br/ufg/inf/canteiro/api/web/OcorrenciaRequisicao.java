package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dominio.TipoOcorrencia;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * Corpo de {@code POST /api/etapas/{etapaId}/ocorrencias} e {@code PUT /api/ocorrencias/{id}}.
 *
 * @param id          UUID opcional (só na criação)
 * @param dataHora    instante da ocorrência (ISO-8601, ex.: {@code 2026-12-01T14:30:00Z})
 * @param tipo        tipo da ocorrência
 * @param gravidade   gravidade
 * @param descricao   descrição
 * @param impactoDias dias de atraso causados (ausente = 0)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OcorrenciaRequisicao(
        @Pattern(regexp = Formatos.UUID, message = Formatos.MSG_UUID) String id,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) Instant dataHora,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) TipoOcorrencia tipo,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) Gravidade gravidade,
        @NotBlank(message = Formatos.MSG_OBRIGATORIO)
        @Size(min = 5, max = 1000, message = "deve ter entre 5 e 1000 caracteres") String descricao,
        @Min(value = 0, message = "não pode ser negativo") Integer impactoDias) {

    /**
     * Converte em DTO sem carimbos de tempo.
     *
     * @param etapaId etapa da ocorrência
     * @return DTO com os dados enviados
     */
    public OcorrenciaDTO paraDTO(String etapaId) {
        return new OcorrenciaDTO(id, null, null, false, etapaId, dataHora, tipo, gravidade, descricao,
                impactoDias == null ? 0 : impactoDias);
    }
}
