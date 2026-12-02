package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.api.servico.MaterialServico;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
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
 * Recurso {@code /api/materiais}.
 */
@RestController
@RequestMapping("/api/materiais")
@Tag(name = "Materiais")
public class MaterialControlador {

    private final MaterialServico servico;

    /**
     * Cria o controller.
     *
     * @param servico casos de uso de material
     */
    public MaterialControlador(MaterialServico servico) {
        this.servico = servico;
    }

    /**
     * Lista os materiais.
     *
     * @return materiais, por nome
     */
    @GetMapping
    @Operation(summary = "Lista os materiais")
    public List<MaterialDTO> listar() {
        return servico.listar();
    }

    /**
     * Cadastra um material.
     *
     * @param requisicao dados do material
     * @return 201 com o material criado e o cabeçalho {@code Location}
     */
    @PostMapping
    @Operation(summary = "Cadastra um material (nome + unidade únicos)")
    public ResponseEntity<MaterialDTO> criar(@Valid @RequestBody MaterialRequisicao requisicao) {
        MaterialDTO material = servico.criar(requisicao.paraDTO());
        return ResponseEntity.created(Localizacao.de("/api/materiais/{id}", material.id())).body(material);
    }

    /**
     * Detalha um material.
     *
     * @param id identificador do material
     * @return o material
     */
    @GetMapping("/{id}")
    @Operation(summary = "Detalha um material")
    public MaterialDTO buscar(@PathVariable String id) {
        return servico.buscar(id);
    }

    /**
     * Atualiza um material.
     *
     * @param id         identificador do material
     * @param requisicao novos dados
     * @return o material atualizado
     */
    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um material (reajuste não altera consumos lançados)")
    public MaterialDTO atualizar(@PathVariable String id, @Valid @RequestBody MaterialRequisicao requisicao) {
        return servico.atualizar(id, requisicao.paraDTO());
    }

    /**
     * Exclui logicamente um material sem consumos.
     *
     * @param id identificador do material
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui um material (422 se tiver consumos)")
    public void excluir(@PathVariable String id) {
        servico.excluir(id);
    }
}
