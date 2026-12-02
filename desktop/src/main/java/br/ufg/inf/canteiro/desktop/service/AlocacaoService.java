package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.RegrasAlocacao;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.desktop.model.LinhaAlocacao;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Casos de uso de {@code Alocacao}, a associação N:M entre funcionário e obra (equipe da obra). O repositório
 * garante as regras: funcionário ativo, obra não concluída e períodos sem sobreposição na mesma obra.
 */
public class AlocacaoService {

    private final Repositorios repos;
    private final Clock relogio;

    /**
     * Cria o service.
     *
     * @param repos   repositórios do SQLite
     * @param relogio relógio que define o "hoje" (alocações vigentes)
     */
    public AlocacaoService(Repositorios repos, Clock relogio) {
        this.repos = Objects.requireNonNull(repos, "repos");
        this.relogio = Objects.requireNonNull(relogio, "relogio");
    }

    /**
     * Lista a equipe da obra: as alocações com o nome de cada funcionário.
     *
     * @param obraId id da obra
     * @return alocações não excluídas, pela data de início
     */
    public List<LinhaAlocacao> listarPorObra(String obraId) {
        String nomeObra = repos.obras().buscarPorId(obraId).map(o -> o.nome()).orElse("");
        LocalDate hoje = LocalDate.now(relogio);
        return repos.alocacoes().listarPorObra(obraId).stream()
                .map(a -> new LinhaAlocacao(a, nomeFuncionario(a.funcionarioId()), nomeObra,
                        RegrasAlocacao.vigenteEm(a, hoje)))
                .toList();
    }

    /**
     * Funcionários que podem ser escolhidos no diálogo de alocação: os ativos e, ao editar, também o funcionário
     * já alocado (mesmo que tenha sido inativado depois).
     *
     * @param funcionarioAtualId funcionário da alocação em edição (nulo para nova alocação)
     * @return funcionários em ordem de nome
     */
    public List<FuncionarioDTO> funcionariosParaAlocar(String funcionarioAtualId) {
        List<FuncionarioDTO> ativos = new ArrayList<>(repos.funcionarios().listarAtivos());
        if (funcionarioAtualId != null && ativos.stream().noneMatch(f -> f.id().equals(funcionarioAtualId))) {
            repos.funcionarios().buscarPorId(funcionarioAtualId).ifPresent(f -> ativos.add(0, f));
        }
        return ativos;
    }

    /**
     * Cria (sem {@code id}) ou atualiza (com {@code id}) uma alocação.
     *
     * @param alocacao dados do formulário
     * @return a alocação gravada
     * @throws br.ufg.inf.canteiro.comum.erro.ValidacaoException     se algum campo for inválido
     * @throws br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException se o funcionário estiver inativo, a obra
     *                                                                concluída ou houver sobreposição de períodos
     */
    public AlocacaoDTO salvar(AlocacaoDTO alocacao) {
        Objects.requireNonNull(alocacao, "alocacao");
        AlocacaoDTO normalizada = new AlocacaoDTO(alocacao.id(), alocacao.criadoEm(), alocacao.atualizadoEm(), false,
                alocacao.funcionarioId(), alocacao.obraId(), alocacao.funcaoNaObra(), alocacao.dataInicio(),
                alocacao.dataFim());
        return normalizada.id() == null
                ? repos.alocacoes().inserir(normalizada)
                : repos.alocacoes().atualizar(normalizada);
    }

    /**
     * Encerra uma alocação em aberto na data informada.
     *
     * @param alocacaoId id da alocação
     * @param dataFim    último dia da alocação
     * @return a alocação atualizada
     */
    public AlocacaoDTO encerrar(String alocacaoId, LocalDate dataFim) {
        AlocacaoDTO a = repos.alocacoes().buscarPorId(alocacaoId)
                .orElseThrow(() -> new br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException(
                        br.ufg.inf.canteiro.comum.evento.NomesEntidade.ALOCACAO, alocacaoId));
        return salvar(new AlocacaoDTO(a.id(), a.criadoEm(), a.atualizadoEm(), false, a.funcionarioId(), a.obraId(),
                a.funcaoNaObra(), a.dataInicio(), dataFim));
    }

    /**
     * Exclui logicamente uma alocação.
     *
     * @param id id da alocação
     */
    public void excluir(String id) {
        repos.alocacoes().excluir(id);
    }

    private String nomeFuncionario(String funcionarioId) {
        return repos.funcionarios().buscarPorId(funcionarioId).map(FuncionarioDTO::nome)
                .orElse("(funcionário excluído)");
    }
}
