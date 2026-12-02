package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Corpo de {@code PUT /api/obras/{obraId}/alvara}. O {@code obraId} vem da rota.
 *
 * @param id           UUID opcional, usado só quando a obra não tem alvará ativo
 * @param numero       número do alvará
 * @param orgaoEmissor órgão emissor
 * @param dataEmissao  data de emissão
 * @param dataValidade data de validade
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AlvaraRequisicao(
        @Pattern(regexp = Formatos.UUID, message = Formatos.MSG_UUID) String id,
        @NotBlank(message = Formatos.MSG_OBRIGATORIO)
        @Size(max = 40, message = "deve ter no máximo 40 caracteres") String numero,
        @NotBlank(message = Formatos.MSG_OBRIGATORIO)
        @Size(max = 120, message = "deve ter no máximo 120 caracteres") String orgaoEmissor,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) LocalDate dataEmissao,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) LocalDate dataValidade) {

    /**
     * Converte em DTO sem carimbos de tempo.
     *
     * @param obraId obra dona do alvará (da rota)
     * @return DTO com os dados enviados
     */
    public AlvaraDTO paraDTO(String obraId) {
        return new AlvaraDTO(id, null, null, false, obraId, numero, orgaoEmissor, dataEmissao, dataValidade);
    }
}
