package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.api.servico.AlvaraServico;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Recurso {@code /api/obras/{obraId}/alvara}: o alvará 1:1 da obra, embutido no documento dela.
 */
@RestController
@RequestMapping("/api/obras/{obraId}/alvara")
@Tag(name = "Alvará")
public class AlvaraControlador {

    private final AlvaraServico servico;

    /**
     * Cria o controller.
     *
     * @param servico casos de uso de alvará
     */
    public AlvaraControlador(AlvaraServico servico) {
        this.servico = servico;
    }

    /**
     * Devolve o alvará ativo da obra.
     *
     * @param obraId identificador da obra
     * @return o alvará
     */
    @GetMapping
    @Operation(summary = "Alvará ativo da obra (404 se não houver)")
    public AlvaraDTO buscar(@PathVariable String obraId) {
        return servico.buscar(obraId);
    }

    /**
     * Cria ou substitui o alvará da obra.
     *
     * @param obraId     identificador da obra
     * @param requisicao dados do alvará
     * @return o alvará gravado
     */
    @PutMapping
    @Operation(summary = "Cria o alvará ou substitui o ativo (mantendo o id)")
    public AlvaraDTO salvar(@PathVariable String obraId, @Valid @RequestBody AlvaraRequisicao requisicao) {
        return servico.salvar(obraId, requisicao.paraDTO(obraId));
    }

    /**
     * Exclui logicamente o alvará da obra.
     *
     * @param obraId identificador da obra
     */
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui o alvará (marca alvara.excluido = true)")
    public void excluir(@PathVariable String obraId) {
        servico.excluir(obraId);
    }
}
