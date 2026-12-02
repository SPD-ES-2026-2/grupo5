package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.api.servico.AlocacaoServico;
import br.ufg.inf.canteiro.api.servico.FuncionarioServico;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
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
 * Recurso {@code /api/funcionarios}, incluindo as alocações do funcionário (lado funcionário da relação N:M).
 */
@RestController
@RequestMapping("/api/funcionarios")
@Tag(name = "Funcionários")
public class FuncionarioControlador {

    private final FuncionarioServico servico;
    private final AlocacaoServico alocacoes;

    /**
     * Cria o controller.
     *
     * @param servico   casos de uso de funcionário
     * @param alocacoes casos de uso de alocação
     */
    public FuncionarioControlador(FuncionarioServico servico, AlocacaoServico alocacoes) {
        this.servico = servico;
        this.alocacoes = alocacoes;
    }

    /**
     * Lista os funcionários.
     *
     * @param ativo filtro opcional pelo campo {@code ativo}
     * @return funcionários encontrados
     */
    @GetMapping
    @Operation(summary = "Lista os funcionários (filtro opcional ?ativo=true|false)")
    public List<FuncionarioDTO> listar(@RequestParam(required = false) Boolean ativo) {
        return servico.listar(ativo);
    }

    /**
     * Cadastra um funcionário.
     *
     * @param requisicao dados do funcionário
     * @return 201 com o funcionário criado e o cabeçalho {@code Location}
     */
    @PostMapping
    @Operation(summary = "Cadastra um funcionário (CPF sem máscara, único)")
    public ResponseEntity<FuncionarioDTO> criar(@Valid @RequestBody FuncionarioRequisicao requisicao) {
        FuncionarioDTO funcionario = servico.criar(requisicao.paraDTO());
        return ResponseEntity.created(Localizacao.de("/api/funcionarios/{id}", funcionario.id())).body(funcionario);
    }

    /**
     * Detalha um funcionário.
     *
     * @param id identificador do funcionário
     * @return o funcionário
     */
    @GetMapping("/{id}")
    @Operation(summary = "Detalha um funcionário")
    public FuncionarioDTO buscar(@PathVariable String id) {
        return servico.buscar(id);
    }

    /**
     * Atualiza um funcionário.
     *
     * @param id         identificador do funcionário
     * @param requisicao novos dados
     * @return o funcionário atualizado
     */
    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um funcionário (inclusive inativar)")
    public FuncionarioDTO atualizar(@PathVariable String id, @Valid @RequestBody FuncionarioRequisicao requisicao) {
        return servico.atualizar(id, requisicao.paraDTO());
    }

    /**
     * Exclui logicamente um funcionário sem alocações.
     *
     * @param id identificador do funcionário
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui um funcionário (422 se tiver alocações; prefira inativar)")
    public void excluir(@PathVariable String id) {
        servico.excluir(id);
    }

    /**
     * Lista as obras em que o funcionário está alocado.
     *
     * @param id identificador do funcionário
     * @return alocações do funcionário
     */
    @GetMapping("/{id}/alocacoes")
    @Operation(summary = "Alocações do funcionário (obras em que trabalha)")
    public List<AlocacaoDTO> alocacoes(@PathVariable String id) {
        return alocacoes.listarPorFuncionario(id);
    }
}
