package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.RegrasConsumo;
import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.desktop.model.LinhaConsumo;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Casos de uso de {@code Consumo}, a associação N:M entre material e etapa. O custo unitário é uma cópia do
 * custo do material no lançamento (feita pelo repositório); o custo total é quantidade × custo da data.
 */
public class ConsumoService {

    private final Repositorios repos;

    /**
     * Cria o service.
     *
     * @param repos repositórios do SQLite
     */
    public ConsumoService(Repositorios repos) {
        this.repos = Objects.requireNonNull(repos, "repos");
    }

    /**
     * Lista os consumos de uma etapa com nome e unidade do material e custo total.
     *
     * @param etapaId id da etapa
     * @return consumos não excluídos, dos mais recentes para os mais antigos
     */
    public List<LinhaConsumo> listarPorEtapa(String etapaId) {
        return repos.consumos().listarPorEtapa(etapaId).stream()
                .map(c -> {
                    Optional<MaterialDTO> material = repos.materiais().buscarPorId(c.materialId());
                    return new LinhaConsumo(c, material.map(MaterialDTO::nome).orElse("(material excluído)"),
                            material.map(MaterialDTO::unidade).orElse(null), RegrasConsumo.custoTotal(c));
                })
                .toList();
    }

    /**
     * Soma o custo total dos consumos de uma etapa.
     *
     * @param etapaId id da etapa
     * @return custo total (escala 2)
     */
    public BigDecimal custoDaEtapa(String etapaId) {
        return repos.consumos().listarPorEtapa(etapaId).stream()
                .map(RegrasConsumo::custoTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_EVEN);
    }

    /**
     * Materiais disponíveis para lançar consumo, em ordem de nome.
     *
     * @return materiais não excluídos
     */
    public List<MaterialDTO> materiais() {
        return repos.materiais().listar();
    }

    /**
     * Custo unitário que será usado no lançamento: o do material hoje para um consumo novo ou com troca de
     * material; o já gravado (snapshot) ao editar mantendo o material.
     *
     * @param existente consumo em edição (nulo para novo)
     * @param material  material escolhido
     * @return custo unitário aplicável
     */
    public BigDecimal custoUnitarioAplicavel(ConsumoDTO existente, MaterialDTO material) {
        if (existente != null && existente.custoUnitarioNaData() != null
                && Objects.equals(existente.materialId(), material.id())) {
            return existente.custoUnitarioNaData();
        }
        return material.custoUnitario();
    }

    /**
     * Prévia do custo total exibida no diálogo enquanto o usuário digita.
     *
     * @param custoUnitario custo unitário aplicável
     * @param quantidade    quantidade (nula ou não positiva = zero)
     * @return custo total (escala 2)
     */
    public BigDecimal custoPrevisto(BigDecimal custoUnitario, BigDecimal quantidade) {
        if (custoUnitario == null || quantidade == null || quantidade.signum() <= 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return RegrasConsumo.custoTotal(quantidade, custoUnitario);
    }

    /**
     * Cria (sem {@code id}) ou atualiza (com {@code id}) um consumo. O custo unitário informado é ignorado: o
     * repositório copia o custo do material (ou mantém o snapshot ao editar sem trocar o material).
     *
     * @param consumo dados do formulário
     * @return o consumo gravado, com o custo unitário da data
     * @throws br.ufg.inf.canteiro.comum.erro.ValidacaoException se quantidade ou data forem inválidas
     */
    public ConsumoDTO salvar(ConsumoDTO consumo) {
        Objects.requireNonNull(consumo, "consumo");
        ConsumoDTO normalizado = new ConsumoDTO(consumo.id(), consumo.criadoEm(), consumo.atualizadoEm(), false,
                consumo.materialId(), consumo.etapaId(), consumo.data(), consumo.quantidade(), null);
        return normalizado.id() == null
                ? repos.consumos().inserir(normalizado)
                : repos.consumos().atualizar(normalizado);
    }

    /**
     * Exclui logicamente um consumo.
     *
     * @param id id do consumo
     */
    public void excluir(String id) {
        repos.consumos().excluir(id);
    }

    /**
     * Símbolo da unidade para exibição ("m³", "saco").
     *
     * @param unidade unidade (pode ser nula)
     * @return símbolo, ou vazio
     */
    public static String simbolo(Unidade unidade) {
        return unidade == null ? "" : unidade.simbolo();
    }
}
