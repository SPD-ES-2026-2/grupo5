package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static br.ufg.inf.canteiro.desktop.util.Formatadores.textoOuNulo;

/**
 * Casos de uso de {@code Material}: catálogo de materiais com unidade e custo unitário vigente.
 */
public class MaterialService {

    private final Repositorios repos;

    /**
     * Cria o service.
     *
     * @param repos repositórios do SQLite
     */
    public MaterialService(Repositorios repos) {
        this.repos = Objects.requireNonNull(repos, "repos");
    }

    /**
     * Lista os materiais em ordem de nome, com busca por nome.
     *
     * @param busca trecho do nome; nulo ou vazio = todos
     * @return materiais não excluídos
     */
    public List<MaterialDTO> listar(String busca) {
        String trecho = busca == null ? "" : busca.strip().toLowerCase(Locale.ROOT);
        return repos.materiais().listar().stream()
                .filter(m -> trecho.isEmpty() || m.nome().toLowerCase(Locale.ROOT).contains(trecho))
                .toList();
    }

    /**
     * Busca um material pelo id.
     *
     * @param id id do material
     * @return o material
     * @throws EntidadeNaoEncontradaException se não existir ou estiver excluído
     */
    public MaterialDTO obter(String id) {
        return repos.materiais().buscarPorId(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.MATERIAL, id));
    }

    /**
     * Cria (sem {@code id}) ou atualiza (com {@code id}) um material. Reajustar o custo não altera consumos já
     * lançados, que guardam o custo da data.
     *
     * @param material dados do formulário
     * @return o material gravado
     * @throws br.ufg.inf.canteiro.comum.erro.ValidacaoException     se algum campo for inválido
     * @throws br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException se já existir o mesmo nome com a mesma unidade
     */
    public MaterialDTO salvar(MaterialDTO material) {
        Objects.requireNonNull(material, "material");
        MaterialDTO normalizado = new MaterialDTO(material.id(), material.criadoEm(), material.atualizadoEm(), false,
                textoOuNulo(material.nome()), material.unidade(), material.custoUnitario());
        return normalizado.id() == null
                ? repos.materiais().inserir(normalizado)
                : repos.materiais().atualizar(normalizado);
    }

    /**
     * Exclui logicamente um material.
     *
     * @param id id do material
     * @throws br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException se houver consumos dele
     */
    public void excluir(String id) {
        repos.materiais().excluir(id);
    }
}
