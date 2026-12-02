package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code POST /api/funcionarios} e {@code PUT /api/funcionarios/{id}}.
 *
 * @param id       UUID opcional (só na criação)
 * @param nome     nome
 * @param cpf      CPF com 11 dígitos, sem máscara
 * @param funcao   função cadastral
 * @param telefone telefone com 10 ou 11 dígitos, sem máscara (opcional)
 * @param ativo    se pode receber alocações (ausente = {@code true})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FuncionarioRequisicao(
        @Pattern(regexp = Formatos.UUID, message = Formatos.MSG_UUID) String id,
        @NotBlank(message = Formatos.MSG_OBRIGATORIO)
        @Size(min = 3, max = 120, message = "deve ter entre 3 e 120 caracteres") String nome,
        @NotNull(message = Formatos.MSG_OBRIGATORIO)
        @Pattern(regexp = "\\d{11}", message = "deve ter 11 dígitos, sem pontos nem traço") String cpf,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) Funcao funcao,
        @Pattern(regexp = "\\d{10,11}", message = "deve ter 10 ou 11 dígitos, sem máscara") String telefone,
        Boolean ativo) {

    /**
     * Converte em DTO sem carimbos de tempo.
     *
     * @return DTO com os dados enviados
     */
    public FuncionarioDTO paraDTO() {
        return new FuncionarioDTO(id, null, null, false, nome, cpf, funcao, telefone, ativo == null || ativo);
    }
}
