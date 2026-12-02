package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Corpo de {@code POST /api/obras} e {@code PUT /api/obras/{id}}: os campos de {@link ObraDTO} que o cliente
 * controla. {@code criadoEm}, {@code atualizadoEm} e {@code excluido}, se enviados, são ignorados.
 *
 * @param id                 UUID opcional (só na criação)
 * @param nome               nome da obra
 * @param endereco           endereço
 * @param cidade             cidade
 * @param uf                 sigla da UF
 * @param responsavelTecnico engenheiro responsável (opcional)
 * @param dataInicio         data de início
 * @param dataPrevistaFim    data prevista de término
 * @param status             status; ausente = {@code PLANEJADA} na criação ou o atual na atualização
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ObraRequisicao(
        @Pattern(regexp = Formatos.UUID, message = Formatos.MSG_UUID) String id,
        @NotBlank(message = Formatos.MSG_OBRIGATORIO)
        @Size(min = 3, max = 120, message = "deve ter entre 3 e 120 caracteres") String nome,
        @NotBlank(message = Formatos.MSG_OBRIGATORIO)
        @Size(max = 200, message = "deve ter no máximo 200 caracteres") String endereco,
        @NotBlank(message = Formatos.MSG_OBRIGATORIO)
        @Size(max = 80, message = "deve ter no máximo 80 caracteres") String cidade,
        @NotNull(message = Formatos.MSG_OBRIGATORIO)
        @Pattern(regexp = "[A-Z]{2}", message = "deve ter duas letras maiúsculas (ex.: GO)") String uf,
        @Size(max = 120, message = "deve ter no máximo 120 caracteres") String responsavelTecnico,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) LocalDate dataInicio,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) LocalDate dataPrevistaFim,
        StatusObra status) {

    /**
     * Converte em DTO sem carimbos de tempo (o serviço os preenche).
     *
     * @return DTO com os dados enviados
     */
    public ObraDTO paraDTO() {
        return new ObraDTO(id, null, null, false, nome, endereco, cidade, uf, responsavelTecnico, dataInicio,
                dataPrevistaFim, status);
    }
}
