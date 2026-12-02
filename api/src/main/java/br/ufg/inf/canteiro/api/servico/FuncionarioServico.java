package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.documento.FuncionarioDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.mapper.FuncionarioMapper;
import br.ufg.inf.canteiro.api.repositorio.AlocacaoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.FuncionarioRepositorio;
import br.ufg.inf.canteiro.comum.dominio.RegrasFuncionario;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Casos de uso de Funcionário. O CPF é único entre os funcionários não excluídos.
 */
@Service
public class FuncionarioServico extends ServicoBase {

    private final FuncionarioRepositorio funcionarios;
    private final AlocacaoRepositorio alocacoes;

    /**
     * Cria o serviço.
     *
     * @param funcionarios repositório de funcionários
     * @param alocacoes    repositório de alocações (para bloquear exclusão com alocações ativas)
     * @param publicador   publicador de eventos de sincronização
     * @param relogio      relógio da aplicação
     */
    public FuncionarioServico(FuncionarioRepositorio funcionarios, AlocacaoRepositorio alocacoes,
                              PublicadorEventos publicador, Clock relogio) {
        super(publicador, relogio);
        this.funcionarios = funcionarios;
        this.alocacoes = alocacoes;
    }

    /**
     * Lista os funcionários não excluídos, por nome.
     *
     * @param ativo filtra pelo campo {@code ativo} ({@code null} = todos)
     * @return funcionários encontrados
     */
    public List<FuncionarioDTO> listar(Boolean ativo) {
        List<FuncionarioDocumento> encontrados = ativo == null
                ? funcionarios.findByExcluidoFalseOrderByNomeAsc()
                : funcionarios.findByExcluidoFalseAndAtivoOrderByNomeAsc(ativo);
        return encontrados.stream().map(FuncionarioMapper::paraDTO).toList();
    }

    /**
     * Busca um funcionário não excluído.
     *
     * @param id identificador do funcionário
     * @return o funcionário
     * @throws EntidadeNaoEncontradaException se não existir
     */
    public FuncionarioDTO buscar(String id) {
        return FuncionarioMapper.paraDTO(funcionarioAtivo(id));
    }

    /**
     * Cadastra um funcionário.
     *
     * @param dados dados do funcionário ({@code id} opcional; CPF e telefone sem máscara)
     * @return o funcionário gravado
     * @throws ValidacaoException      se algum campo for inválido (inclusive dígitos do CPF)
     * @throws RegraDeNegocioException se outro funcionário não excluído já tiver o CPF
     */
    public FuncionarioDTO criar(FuncionarioDTO dados) {
        Instant agora = agora();
        FuncionarioDTO funcionario = new FuncionarioDTO(idOuNovo(dados.id()), agora, agora, false, dados.nome(),
                dados.cpf(), dados.funcao(), dados.telefone(), dados.ativo());
        validar(funcionario);
        funcionarios.insert(FuncionarioMapper.paraDocumento(funcionario));
        publicador.publicar(TipoOperacao.CREATE, funcionario);
        return funcionario;
    }

    /**
     * Atualiza um funcionário (inclusive inativar, que é a alternativa à exclusão).
     *
     * @param id    identificador do funcionário
     * @param dados novos dados
     * @return o funcionário atualizado
     * @throws EntidadeNaoEncontradaException se o funcionário não existir
     * @throws ValidacaoException             se algum campo for inválido
     * @throws RegraDeNegocioException        se outro funcionário não excluído já tiver o CPF
     */
    public FuncionarioDTO atualizar(String id, FuncionarioDTO dados) {
        FuncionarioDocumento atual = funcionarioAtivo(id);
        FuncionarioDTO funcionario = new FuncionarioDTO(id, atual.getCriadoEm(), agora(), false, dados.nome(),
                dados.cpf(), dados.funcao(), dados.telefone(), dados.ativo());
        validar(funcionario);
        funcionarios.save(FuncionarioMapper.paraDocumento(funcionario));
        publicador.publicar(TipoOperacao.UPDATE, funcionario);
        return funcionario;
    }

    /**
     * Exclui logicamente um funcionário sem alocações ativas.
     *
     * @param id identificador do funcionário
     * @throws EntidadeNaoEncontradaException se o funcionário não existir
     * @throws RegraDeNegocioException        se ele tiver alocações não excluídas (sugere-se inativar)
     */
    public void excluir(String id) {
        FuncionarioDocumento funcionario = funcionarioAtivo(id);
        if (alocacoes.existsByFuncionarioIdAndExcluidoFalse(id)) {
            throw new RegraDeNegocioException("O funcionário " + funcionario.getNome()
                    + " tem alocações e não pode ser excluído; inative-o em vez de excluir.");
        }
        funcionario.marcarExcluido(agora());
        funcionarios.save(funcionario);
        publicador.publicar(TipoOperacao.DELETE, FuncionarioMapper.paraDTO(funcionario));
    }

    private void validar(FuncionarioDTO funcionario) {
        RegrasFuncionario.validar(funcionario);
        if (funcionarios.existsByCpfAndExcluidoFalseAndIdNot(funcionario.cpf(), funcionario.id())) {
            throw new RegraDeNegocioException("Já existe um funcionário cadastrado com o CPF " + funcionario.cpf()
                    + ".");
        }
    }

    private FuncionarioDocumento funcionarioAtivo(String id) {
        return funcionarios.findByIdAndExcluidoFalse(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.FUNCIONARIO, id));
    }
}
