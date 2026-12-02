package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.api.servico.ObraServico;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.ResumoObraDTO;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Recurso {@code /api/obras}: CRUD de obras e resumo calculado.
 */
@RestController
@RequestMapping("/api/obras")
@Tag(name = "Obras")
public class ObraControlador {

    private final ObraServico servico;

    /**
     * Cria o controller.
     *
     * @param servico casos de uso de obra
     */
    public ObraControlador(ObraServico servico) {
        this.servico = servico;
    }

    /**
     * Lista as obras não excluídas.
     *
     * @param status filtro opcional por status
     * @param nome   filtro opcional por trecho do nome
     * @return obras encontradas
     */
    @GetMapping
    @Operation(summary = "Lista as obras (filtros opcionais por status e trecho do nome)")
    public List<ObraDTO> listar(@RequestParam(required = false) StatusObra status,
                                @RequestParam(required = false) String nome) {
        return servico.listar(status, nome);
    }

    /**
     * Cadastra uma obra.
     *
     * @param requisicao dados da obra
     * @return 201 com a obra criada e o cabeçalho {@code Location}
     */
    @PostMapping
    @Operation(summary = "Cadastra uma obra (aceita id UUID opcional)")
    public ResponseEntity<ObraDTO> criar(@Valid @RequestBody ObraRequisicao requisicao) {
        ObraDTO obra = servico.criar(requisicao.paraDTO());
        return ResponseEntity.created(Localizacao.de("/api/obras/{id}", obra.id())).body(obra);
    }

    /**
     * Detalha uma obra.
     *
     * @param id identificador da obra
     * @return a obra
     */
    @GetMapping("/{id}")
    @Operation(summary = "Detalha uma obra")
    public ObraDTO buscar(@PathVariable String id) {
        return servico.buscar(id);
    }

    /**
     * Atualiza uma obra, inclusive a transição de status.
     *
     * @param id         identificador da obra
     * @param requisicao novos dados
     * @return a obra atualizada
     */
    @PutMapping("/{id}")
    @Operation(summary = "Atualiza uma obra (inclui transição de status)")
    public ObraDTO atualizar(@PathVariable String id, @Valid @RequestBody ObraRequisicao requisicao) {
        return servico.atualizar(id, requisicao.paraDTO());
    }

    /**
     * Exclui logicamente a obra, em cascata.
     *
     * @param id identificador da obra
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui a obra (lógica, em cascata: alvará, etapas, ocorrências, consumos, alocações)")
    public void excluir(@PathVariable String id) {
        servico.excluir(id);
    }

    /**
     * Calcula o resumo da obra.
     *
     * @param id identificador da obra
     * @return resumo (percentual geral, etapas por status, impacto, custo, equipe, alvará)
     */
    @GetMapping("/{id}/resumo")
    @Operation(summary = "Resumo calculado da obra")
    public ResumoObraDTO resumo(@PathVariable String id) {
        return servico.resumo(id);
    }
}
