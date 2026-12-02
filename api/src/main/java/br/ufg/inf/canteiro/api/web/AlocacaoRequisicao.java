package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

/**
 * Corpo de {@code POST /api/obras/{obraId}/alocacoes} e {@code PUT /api/alocacoes/{id}}. O {@code obraId} vem
 * da rota (ou da alocação já gravada).
 *
 * @param id            UUID opcional (só na criação)
 * @param funcionarioId funcionário alocado
 * @param funcaoNaObra  função exercida na obra
 * @param dataInicio    início da alocação
 * @param dataFim       fim da alocação ({@code null} = em aberto)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AlocacaoRequisicao(
        @Pattern(regexp = Formatos.UUID, message = Formatos.MSG_UUID) String id,
        @NotNull(message = Formatos.MSG_OBRIGATORIO)
        @Pattern(regexp = Formatos.UUID, message = Formatos.MSG_UUID) String funcionarioId,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) Funcao funcaoNaObra,
        @NotNull(message = Formatos.MSG_OBRIGATORIO) LocalDate dataInicio,
        LocalDate dataFim) {

    /**
     * Converte em DTO sem carimbos de tempo.
     *
     * @param obraId obra da alocação
     * @return DTO com os dados enviados
     */
    public AlocacaoDTO paraDTO(String obraId) {
        return new AlocacaoDTO(id, null, null, false, funcionarioId, obraId, funcaoNaObra, dataInicio, dataFim);
    }
}
