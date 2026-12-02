package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.api.servico.EtapaServico;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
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
 * Recursos de etapa: {@code /api/obras/{obraId}/etapas} (lado 1 da relação 1:N) e {@code /api/etapas/{id}}.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Etapas")
public class EtapaControlador {

    private final EtapaServico servico;

    /**
     * Cria o controller.
     *
     * @param servico casos de uso de etapa
     */
    public EtapaControlador(EtapaServico servico) {
        this.servico = servico;
    }

    /**
     * Lista as etapas da obra.
     *
     * @param obraId identificador da obra
     * @return etapas, pela ordem
     */
    @GetMapping("/obras/{obraId}/etapas")
    @Operation(summary = "Etapas da obra, pela ordem")
    public List<EtapaDTO> listar(@PathVariable String obraId) {
        return servico.listarPorObra(obraId);
    }

    /**
     * Cadastra uma etapa na obra.
     *
     * @param obraId     identificador da obra
     * @param requisicao dados da etapa
     * @return 201 com a etapa criada e o cabeçalho {@code Location}
     */
    @PostMapping("/obras/{obraId}/etapas")
    @Operation(summary = "Cadastra uma etapa (status derivado do percentual)")
    public ResponseEntity<EtapaDTO> criar(@PathVariable String obraId,
                                          @Valid @RequestBody EtapaRequisicao requisicao) {
        EtapaDTO etapa = servico.criar(obraId, requisicao.paraDTO(obraId));
        return ResponseEntity.created(Localizacao.de("/api/etapas/{id}", etapa.id())).body(etapa);
    }

    /**
     * Detalha uma etapa.
     *
     * @param id identificador da etapa
     * @return a etapa
     */
    @GetMapping("/etapas/{id}")
    @Operation(summary = "Detalha uma etapa")
    public EtapaDTO buscar(@PathVariable String id) {
        return servico.buscar(id);
    }

    /**
     * Atualiza uma etapa.
     *
     * @param id         identificador da etapa
     * @param requisicao novos dados
     * @return a etapa atualizada
     */
    @PutMapping("/etapas/{id}")
    @Operation(summary = "Atualiza uma etapa (recalcula o status)")
    public EtapaDTO atualizar(@PathVariable String id, @Valid @RequestBody EtapaRequisicao requisicao) {
        return servico.atualizar(id, requisicao.paraDTO(null));
    }

    /**
     * Exclui logicamente a etapa, em cascata.
     *
     * @param id identificador da etapa
     */
    @DeleteMapping("/etapas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui a etapa (lógica, em cascata: ocorrências e consumos)")
    public void excluir(@PathVariable String id) {
        servico.excluir(id);
    }
}
