package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.api.servico.ConsumoServico;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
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
 * Recursos de consumo (N:M material–etapa): {@code /api/etapas/{etapaId}/consumos} e {@code /api/consumos/{id}}.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Consumos")
public class ConsumoControlador {

    private final ConsumoServico servico;

    /**
     * Cria o controller.
     *
     * @param servico casos de uso de consumo
     */
    public ConsumoControlador(ConsumoServico servico) {
        this.servico = servico;
    }

    /**
     * Lista os consumos da etapa.
     *
     * @param etapaId identificador da etapa
     * @return consumos, dos mais recentes para os mais antigos
     */
    @GetMapping("/etapas/{etapaId}/consumos")
    @Operation(summary = "Consumos de material da etapa")
    public List<ConsumoDTO> listar(@PathVariable String etapaId) {
        return servico.listarPorEtapa(etapaId);
    }

    /**
     * Registra um consumo de material na etapa.
     *
     * @param etapaId    identificador da etapa
     * @param requisicao dados do consumo
     * @return 201 com o consumo criado e o cabeçalho {@code Location}
     */
    @PostMapping("/etapas/{etapaId}/consumos")
    @Operation(summary = "Registra um consumo (copia o custo unitário vigente do material)")
    public ResponseEntity<ConsumoDTO> criar(@PathVariable String etapaId,
                                            @Valid @RequestBody ConsumoRequisicao requisicao) {
        ConsumoDTO consumo = servico.criar(etapaId, requisicao.paraDTO(etapaId));
        return ResponseEntity.created(Localizacao.de("/api/consumos/{id}", consumo.id())).body(consumo);
    }

    /**
     * Detalha um consumo.
     *
     * @param id identificador do consumo
     * @return o consumo
     */
    @GetMapping("/consumos/{id}")
    @Operation(summary = "Detalha um consumo")
    public ConsumoDTO buscar(@PathVariable String id) {
        return servico.buscar(id);
    }

    /**
     * Atualiza um consumo.
     *
     * @param id         identificador do consumo
     * @param requisicao novos dados
     * @return o consumo atualizado
     */
    @PutMapping("/consumos/{id}")
    @Operation(summary = "Atualiza um consumo (novo custo só se o material mudar)")
    public ConsumoDTO atualizar(@PathVariable String id, @Valid @RequestBody ConsumoRequisicao requisicao) {
        return servico.atualizar(id, requisicao.paraDTO(null));
    }

    /**
     * Exclui logicamente um consumo.
     *
     * @param id identificador do consumo
     */
    @DeleteMapping("/consumos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui um consumo (lógica)")
    public void excluir(@PathVariable String id) {
        servico.excluir(id);
    }
}
