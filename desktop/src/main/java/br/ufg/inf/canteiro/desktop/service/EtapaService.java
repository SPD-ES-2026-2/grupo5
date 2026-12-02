package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.RegrasEtapa;
import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

import static br.ufg.inf.canteiro.desktop.util.Formatadores.textoOuNulo;

/**
 * Casos de uso de {@code Etapa} (1:N com a obra). O status da etapa nunca é escolhido pelo usuário: é derivado
 * do percentual concluído pelo repositório a cada gravação.
 */
public class EtapaService {

    private final Repositorios repos;

    /**
     * Cria o service.
     *
     * @param repos   repositórios do SQLite
     * @param relogio relógio da aplicação (reservado para regras com data)
     */
    public EtapaService(Repositorios repos, Clock relogio) {
        this.repos = Objects.requireNonNull(repos, "repos");
        Objects.requireNonNull(relogio, "relogio");
    }

    /**
     * Lista as etapas de uma obra pela ordem.
     *
     * @param obraId id da obra
     * @return etapas não excluídas
     */
    public List<EtapaDTO> listarPorObra(String obraId) {
        return repos.etapas().listarPorObra(obraId);
    }

    /**
     * Busca uma etapa pelo id.
     *
     * @param id id da etapa
     * @return a etapa
     * @throws EntidadeNaoEncontradaException se não existir ou estiver excluída
     */
    public EtapaDTO obter(String id) {
        return repos.etapas().buscarPorId(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.ETAPA, id));
    }

    /**
     * Cria (sem {@code id}) ou atualiza (com {@code id}) uma etapa. O status informado é ignorado e recalculado
     * a partir do percentual.
     *
     * @param etapa dados do formulário
     * @return a etapa gravada, com o status derivado
     * @throws br.ufg.inf.canteiro.comum.erro.ValidacaoException     se algum campo for inválido
     * @throws br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException se a ordem já estiver em uso na obra
     */
    public EtapaDTO salvar(EtapaDTO etapa) {
        Objects.requireNonNull(etapa, "etapa");
        EtapaDTO normalizada = new EtapaDTO(etapa.id(), etapa.criadoEm(), etapa.atualizadoEm(), false,
                etapa.obraId(), textoOuNulo(etapa.nome()), etapa.ordem(), etapa.dataInicioPrevista(),
                etapa.dataFimPrevista(), etapa.percentualConcluido(), null);
        return normalizada.id() == null ? repos.etapas().inserir(normalizada) : repos.etapas().atualizar(normalizada);
    }

    /**
     * Atualiza só o percentual concluído de uma etapa (o status é recalculado).
     *
     * @param etapaId    id da etapa
     * @param percentual novo percentual (0 a 100)
     * @return a etapa atualizada
     */
    public EtapaDTO atualizarPercentual(String etapaId, int percentual) {
        EtapaDTO e = obter(etapaId);
        return salvar(new EtapaDTO(e.id(), e.criadoEm(), e.atualizadoEm(), false, e.obraId(), e.nome(), e.ordem(),
                e.dataInicioPrevista(), e.dataFimPrevista(), percentual, null));
    }

    /**
     * Exclui logicamente a etapa, com as suas ocorrências e consumos.
     *
     * @param id id da etapa
     */
    public void excluir(String id) {
        repos.etapas().excluir(id);
    }

    /**
     * Sugere a próxima ordem livre para uma nova etapa da obra (maior ordem + 1).
     *
     * @param obraId id da obra
     * @return próxima ordem (1 se a obra não tiver etapas)
     */
    public int proximaOrdem(String obraId) {
        return listarPorObra(obraId).stream().mapToInt(EtapaDTO::ordem).max().orElse(0) + 1;
    }

    /**
     * Status que a etapa terá com o percentual informado (prévia exibida no formulário).
     *
     * @param percentual percentual de 0 a 100
     * @return status derivado
     */
    public StatusEtapa statusPara(int percentual) {
        return RegrasEtapa.statusPara(percentual);
    }
}
