package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.RegrasAlocacao;
import br.ufg.inf.canteiro.comum.dominio.ValidadorCpf;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.desktop.model.LinhaAlocacao;
import br.ufg.inf.canteiro.desktop.util.Formatadores;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static br.ufg.inf.canteiro.desktop.util.Formatadores.textoOuNulo;

/**
 * Casos de uso de {@code Funcionario}: cadastro com CPF e telefone digitados com ou sem máscara, inativação e
 * reativação, exclusão (só sem alocações) e consulta das obras em que o funcionário está alocado.
 */
public class FuncionarioService {

    private final Repositorios repos;
    private final Clock relogio;

    /**
     * Cria o service.
     *
     * @param repos   repositórios do SQLite
     * @param relogio relógio que define o "hoje" (alocações vigentes)
     */
    public FuncionarioService(Repositorios repos, Clock relogio) {
        this.repos = Objects.requireNonNull(repos, "repos");
        this.relogio = Objects.requireNonNull(relogio, "relogio");
    }

    /**
     * Lista funcionários em ordem de nome, com busca por nome ou CPF.
     *
     * @param busca            trecho do nome ou dígitos do CPF; nulo ou vazio = todos
     * @param incluirInativos  {@code false} para listar só os ativos
     * @return funcionários não excluídos que atendem aos filtros
     */
    public List<FuncionarioDTO> listar(String busca, boolean incluirInativos) {
        String trecho = busca == null ? "" : busca.strip().toLowerCase(Locale.ROOT);
        String digitos = Formatadores.somenteDigitos(trecho);
        return repos.funcionarios().listar().stream()
                .filter(f -> incluirInativos || f.ativo())
                .filter(f -> trecho.isEmpty()
                        || f.nome().toLowerCase(Locale.ROOT).contains(trecho)
                        || (digitos != null && f.cpf().contains(digitos)))
                .toList();
    }

    /**
     * Lista só os funcionários ativos (os que podem ser alocados).
     *
     * @return funcionários ativos em ordem de nome
     */
    public List<FuncionarioDTO> listarAtivos() {
        return repos.funcionarios().listarAtivos();
    }

    /**
     * Busca um funcionário pelo id.
     *
     * @param id id do funcionário
     * @return o funcionário
     * @throws EntidadeNaoEncontradaException se não existir ou estiver excluído
     */
    public FuncionarioDTO obter(String id) {
        return repos.funcionarios().buscarPorId(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.FUNCIONARIO, id));
    }

    /**
     * Cria (sem {@code id}) ou atualiza (com {@code id}) um funcionário. O CPF e o telefone podem vir com
     * máscara: são gravados só com os dígitos.
     *
     * @param funcionario dados do formulário
     * @return o funcionário gravado
     * @throws br.ufg.inf.canteiro.comum.erro.ValidacaoException     se algum campo for inválido (CPF, telefone)
     * @throws br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException se o CPF já estiver cadastrado
     */
    public FuncionarioDTO salvar(FuncionarioDTO funcionario) {
        Objects.requireNonNull(funcionario, "funcionario");
        String cpf = textoOuNulo(funcionario.cpf());
        FuncionarioDTO normalizado = new FuncionarioDTO(funcionario.id(), funcionario.criadoEm(),
                funcionario.atualizadoEm(), false, textoOuNulo(funcionario.nome()),
                cpf == null ? null : ValidadorCpf.normalizar(cpf), funcionario.funcao(),
                Formatadores.somenteDigitos(funcionario.telefone()), funcionario.ativo());
        return normalizado.id() == null
                ? repos.funcionarios().inserir(normalizado)
                : repos.funcionarios().atualizar(normalizado);
    }

    /**
     * Inativa um funcionário: ele deixa de poder ser alocado, mas o histórico é mantido.
     *
     * @param id id do funcionário
     * @return o funcionário atualizado
     */
    public FuncionarioDTO inativar(String id) {
        return definirAtivo(id, false);
    }

    /**
     * Reativa um funcionário inativo.
     *
     * @param id id do funcionário
     * @return o funcionário atualizado
     */
    public FuncionarioDTO reativar(String id) {
        return definirAtivo(id, true);
    }

    /**
     * Exclui logicamente um funcionário.
     *
     * @param id id do funcionário
     * @throws br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException se ele tiver alocações (inative-o)
     */
    public void excluir(String id) {
        repos.funcionarios().excluir(id);
    }

    /**
     * Lista as alocações do funcionário com o nome de cada obra.
     *
     * @param funcionarioId id do funcionário
     * @return alocações não excluídas, da mais antiga para a mais recente
     */
    public List<LinhaAlocacao> alocacoesDoFuncionario(String funcionarioId) {
        FuncionarioDTO funcionario = obter(funcionarioId);
        LocalDate hoje = LocalDate.now(relogio);
        return repos.alocacoes().listarPorFuncionario(funcionarioId).stream()
                .map(a -> new LinhaAlocacao(a, funcionario.nome(), nomeObra(a), RegrasAlocacao.vigenteEm(a, hoje)))
                .toList();
    }

    private String nomeObra(AlocacaoDTO alocacao) {
        return repos.obras().buscarPorId(alocacao.obraId()).map(ObraDTO::nome).orElse("(obra excluída)");
    }

    private FuncionarioDTO definirAtivo(String id, boolean ativo) {
        FuncionarioDTO f = obter(id);
        return repos.funcionarios().atualizar(new FuncionarioDTO(f.id(), f.criadoEm(), f.atualizadoEm(), false,
                f.nome(), f.cpf(), f.funcao(), f.telefone(), ativo));
    }
}
