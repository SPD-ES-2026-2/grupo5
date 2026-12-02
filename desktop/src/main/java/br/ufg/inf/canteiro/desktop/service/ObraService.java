package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.RegrasObra;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.ResumoObraDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.desktop.model.LinhaObra;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;

import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static br.ufg.inf.canteiro.desktop.util.Formatadores.textoOuNulo;

/**
 * Casos de uso de {@code Obra}: listar com busca e filtro, criar, editar (inclusive mudar o status pelas
 * transições permitidas) e excluir em cascata.
 */
public class ObraService {

    private final Repositorios repos;
    private final ResumoService resumos;

    /**
     * Cria o service.
     *
     * @param repos   repositórios do SQLite
     * @param relogio relógio que define o "hoje" (situação do alvará na lista)
     */
    public ObraService(Repositorios repos, Clock relogio) {
        this.repos = Objects.requireNonNull(repos, "repos");
        this.resumos = new ResumoService(repos, relogio);
    }

    /**
     * Lista as obras não excluídas, em ordem de nome.
     *
     * @return obras
     */
    public List<ObraDTO> listar() {
        return repos.obras().listar();
    }

    /**
     * Lista as obras para a tabela, com percentual geral e situação do alvará, aplicando busca e filtro.
     *
     * @param busca  trecho do nome (sem diferenciar maiúsculas); nulo ou vazio = todas
     * @param status status desejado; nulo = todos
     * @return linhas da tabela de obras
     */
    public List<LinhaObra> listarLinhas(String busca, StatusObra status) {
        String trecho = busca == null ? "" : busca.strip().toLowerCase(Locale.ROOT);
        List<ObraDTO> obras = status == null ? repos.obras().listar() : repos.obras().listarPorStatus(status);
        return obras.stream()
                .filter(o -> trecho.isEmpty() || o.nome().toLowerCase(Locale.ROOT).contains(trecho))
                .map(o -> {
                    ResumoObraDTO resumo = resumos.resumir(o);
                    return new LinhaObra(o, resumo.percentualGeral(), resumo.situacaoAlvara());
                })
                .toList();
    }

    /**
     * Busca uma obra pelo id.
     *
     * @param id id da obra
     * @return a obra
     * @throws EntidadeNaoEncontradaException se não existir ou estiver excluída
     */
    public ObraDTO obter(String id) {
        return repos.obras().buscarPorId(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.OBRA, id));
    }

    /**
     * Cria (sem {@code id}) ou atualiza (com {@code id}) uma obra. Textos são aparados, a UF vai para maiúsculas
     * e o status nulo vira {@link StatusObra#PLANEJADA}.
     *
     * @param obra dados do formulário
     * @return a obra gravada
     * @throws br.ufg.inf.canteiro.comum.erro.ValidacaoException     se algum campo for inválido
     * @throws br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException se a mudança de status não for permitida
     */
    public ObraDTO salvar(ObraDTO obra) {
        Objects.requireNonNull(obra, "obra");
        String uf = textoOuNulo(obra.uf());
        ObraDTO normalizada = new ObraDTO(obra.id(), obra.criadoEm(), obra.atualizadoEm(), false,
                textoOuNulo(obra.nome()), textoOuNulo(obra.endereco()), textoOuNulo(obra.cidade()),
                uf == null ? null : uf.toUpperCase(Locale.ROOT), textoOuNulo(obra.responsavelTecnico()),
                obra.dataInicio(), obra.dataPrevistaFim(),
                obra.status() == null ? StatusObra.PLANEJADA : obra.status());
        return normalizada.id() == null ? repos.obras().inserir(normalizada) : repos.obras().atualizar(normalizada);
    }

    /**
     * Exclui logicamente a obra e, em cascata, o alvará, as etapas (com ocorrências e consumos) e as alocações.
     *
     * @param id id da obra
     * @throws EntidadeNaoEncontradaException se não existir
     */
    public void excluir(String id) {
        repos.obras().excluir(id);
    }

    /**
     * Status que podem ser escolhidos no formulário: para uma obra nova, {@code PLANEJADA} ou
     * {@code EM_ANDAMENTO}; para uma existente, o atual e os permitidos por
     * {@link RegrasObra#transicaoPermitida}.
     *
     * @param atual status atual (nulo para obra nova)
     * @return status oferecidos, na ordem do enum
     */
    public List<StatusObra> statusPermitidos(StatusObra atual) {
        if (atual == null) {
            return List.of(StatusObra.PLANEJADA, StatusObra.EM_ANDAMENTO);
        }
        return Arrays.stream(StatusObra.values())
                .filter(s -> RegrasObra.transicaoPermitida(atual, s))
                .toList();
    }
}
