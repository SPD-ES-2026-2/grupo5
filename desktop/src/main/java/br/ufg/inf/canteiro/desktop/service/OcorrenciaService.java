package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;

import java.util.List;
import java.util.Objects;

import static br.ufg.inf.canteiro.desktop.util.Formatadores.textoOuNulo;

/**
 * Casos de uso de {@code Ocorrencia} (1:N com a etapa): o diário do que aconteceu no canteiro.
 */
public class OcorrenciaService {

    private final Repositorios repos;

    /**
     * Cria o service.
     *
     * @param repos repositórios do SQLite
     */
    public OcorrenciaService(Repositorios repos) {
        this.repos = Objects.requireNonNull(repos, "repos");
    }

    /**
     * Lista as ocorrências de uma etapa, das mais recentes para as mais antigas.
     *
     * @param etapaId id da etapa
     * @return ocorrências não excluídas
     */
    public List<OcorrenciaDTO> listarPorEtapa(String etapaId) {
        return repos.ocorrencias().listarPorEtapa(etapaId);
    }

    /**
     * Cria (sem {@code id}) ou atualiza (com {@code id}) uma ocorrência.
     *
     * @param ocorrencia dados do formulário
     * @return a ocorrência gravada
     * @throws br.ufg.inf.canteiro.comum.erro.ValidacaoException se algum campo for inválido (ex.: data futura,
     *                                                            acidente com gravidade baixa)
     */
    public OcorrenciaDTO salvar(OcorrenciaDTO ocorrencia) {
        Objects.requireNonNull(ocorrencia, "ocorrencia");
        OcorrenciaDTO normalizada = new OcorrenciaDTO(ocorrencia.id(), ocorrencia.criadoEm(),
                ocorrencia.atualizadoEm(), false, ocorrencia.etapaId(), ocorrencia.dataHora(), ocorrencia.tipo(),
                ocorrencia.gravidade(), textoOuNulo(ocorrencia.descricao()), ocorrencia.impactoDias());
        return normalizada.id() == null
                ? repos.ocorrencias().inserir(normalizada)
                : repos.ocorrencias().atualizar(normalizada);
    }

    /**
     * Exclui logicamente uma ocorrência.
     *
     * @param id id da ocorrência
     */
    public void excluir(String id) {
        repos.ocorrencias().excluir(id);
    }
}
