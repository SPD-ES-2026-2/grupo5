package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.api.servico.OcorrenciaServico;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Recursos de ocorrência: {@code /api/etapas/{etapaId}/ocorrencias} e {@code /api/ocorrencias/{id}}.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Ocorrências")
public class OcorrenciaControlador {

    private final OcorrenciaServico servico;

    /**
     * Cria o controller.
     *
     * @param servico casos de uso de ocorrência
     */
    public OcorrenciaControlador(OcorrenciaServico servico) {
        this.servico = servico;
    }

    /**
     * Lista as ocorrências da etapa.
     *
     * @param etapaId identificador da etapa
     * @return ocorrências, das mais recentes para as mais antigas
     */
    @GetMapping("/etapas/{etapaId}/ocorrencias")
    @Operation(summary = "Ocorrências da etapa")
    public List<OcorrenciaDTO> listar(@PathVariable String etapaId) {
        return servico.listarPorEtapa(etapaId);
    }

    /**
     * Registra uma ocorrência na etapa.
     *
     * @param etapaId    identificador da etapa
     * @param requisicao dados da ocorrência
     * @return 201 com a ocorrência criada e o cabeçalho {@code Location}
     */
    @PostMapping("/etapas/{etapaId}/ocorrencias")
    @Operation(summary = "Registra uma ocorrência no diário da etapa")
    public ResponseEntity<OcorrenciaDTO> criar(@PathVariable String etapaId,
                                               @Valid @RequestBody OcorrenciaRequisicao requisicao) {
        OcorrenciaDTO ocorrencia = servico.criar(etapaId, requisicao.paraDTO(etapaId));
        return ResponseEntity.created(Localizacao.de("/api/ocorrencias/{id}", ocorrencia.id())).body(ocorrencia);
    }

    /**
     * Detalha uma ocorrência.
     *
     * @param id identificador da ocorrência
     * @return a ocorrência
     */
    @GetMapping("/ocorrencias/{id}")
    @Operation(summary = "Detalha uma ocorrência")
    public OcorrenciaDTO buscar(@PathVariable String id) {
        return servico.buscar(id);
    }

    /**
     * Atualiza uma ocorrência.
     *
     * @param id         identificador da ocorrência
     * @param requisicao novos dados
     * @return a ocorrência atualizada
     */
    @PutMapping("/ocorrencias/{id}")
    @Operation(summary = "Atualiza uma ocorrência")
    public OcorrenciaDTO atualizar(@PathVariable String id, @Valid @RequestBody OcorrenciaRequisicao requisicao) {
        return servico.atualizar(id, requisicao.paraDTO(null));
    }

    /**
     * Exclui logicamente uma ocorrência.
     *
     * @param id identificador da ocorrência
     */
    @DeleteMapping("/ocorrencias/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui uma ocorrência (lógica)")
    public void excluir(@PathVariable String id) {
        servico.excluir(id);
    }
}
