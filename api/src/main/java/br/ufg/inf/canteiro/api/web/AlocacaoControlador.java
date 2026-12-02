package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.api.servico.AlocacaoServico;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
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
 * Recursos de alocação (N:M funcionário–obra): {@code /api/obras/{obraId}/alocacoes} (equipe da obra) e
 * {@code /api/alocacoes/{id}}.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Alocações")
public class AlocacaoControlador {

    private final AlocacaoServico servico;

    /**
     * Cria o controller.
     *
     * @param servico casos de uso de alocação
     */
    public AlocacaoControlador(AlocacaoServico servico) {
        this.servico = servico;
    }

    /**
     * Lista a equipe da obra.
     *
     * @param obraId identificador da obra
     * @return alocações da obra
     */
    @GetMapping("/obras/{obraId}/alocacoes")
    @Operation(summary = "Equipe da obra (alocações)")
    public List<AlocacaoDTO> listar(@PathVariable String obraId) {
        return servico.listarPorObra(obraId);
    }

    /**
     * Aloca um funcionário na obra.
     *
     * @param obraId     identificador da obra
     * @param requisicao dados da alocação
     * @return 201 com a alocação criada e o cabeçalho {@code Location}
     */
    @PostMapping("/obras/{obraId}/alocacoes")
    @Operation(summary = "Aloca um funcionário ativo na obra (sem sobreposição de períodos)")
    public ResponseEntity<AlocacaoDTO> criar(@PathVariable String obraId,
                                             @Valid @RequestBody AlocacaoRequisicao requisicao) {
        AlocacaoDTO alocacao = servico.criar(obraId, requisicao.paraDTO(obraId));
        return ResponseEntity.created(Localizacao.de("/api/alocacoes/{id}", alocacao.id())).body(alocacao);
    }

    /**
     * Detalha uma alocação.
     *
     * @param id identificador da alocação
     * @return a alocação
     */
    @GetMapping("/alocacoes/{id}")
    @Operation(summary = "Detalha uma alocação")
    public AlocacaoDTO buscar(@PathVariable String id) {
        return servico.buscar(id);
    }

    /**
     * Atualiza uma alocação.
     *
     * @param id         identificador da alocação
     * @param requisicao novos dados
     * @return a alocação atualizada
     */
    @PutMapping("/alocacoes/{id}")
    @Operation(summary = "Atualiza uma alocação (ex.: encerrar o período)")
    public AlocacaoDTO atualizar(@PathVariable String id, @Valid @RequestBody AlocacaoRequisicao requisicao) {
        return servico.atualizar(id, requisicao.paraDTO(null));
    }

    /**
     * Exclui logicamente uma alocação.
     *
     * @param id identificador da alocação
     */
    @DeleteMapping("/alocacoes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui uma alocação (lógica)")
    public void excluir(@PathVariable String id) {
        servico.excluir(id);
    }
}
