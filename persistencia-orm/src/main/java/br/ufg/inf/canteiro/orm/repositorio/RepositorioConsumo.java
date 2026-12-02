package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.RegrasConsumo;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.orm.mapper.ConsumoMapper;
import br.ufg.inf.canteiro.orm.modelo.Consumo;
import br.ufg.inf.canteiro.orm.modelo.EntidadeBase;
import br.ufg.inf.canteiro.orm.modelo.Etapa;
import com.j256.ormlite.stmt.QueryBuilder;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/**
 * Repositório de consumos (associativa N:M Material–Etapa).
 *
 * <p><b>Snapshot de custo:</b> na inserção, {@code custoUnitarioNaData} é copiado do custo atual do material
 * (o valor recebido no DTO é ignorado). Na atualização ele é mantido, e só é copiado de novo se o
 * {@code materialId} mudar. Antes de gravar: valida com {@link RegrasConsumo#validar} (data não futura segundo o
 * relógio do banco, quantidade {@code > 0} com até 3 casas) e exige material e etapa existentes e não excluídos.</p>
 */
public class RepositorioConsumo extends RepositorioBase<Consumo, ConsumoDTO> {

    RepositorioConsumo(Repositorios repositorios) {
        super(repositorios, Consumo.class, ConsumoDTO.class, NomesEntidade.CONSUMO, ConsumoMapper::paraDTO,
                ConsumoMapper::paraEntidade);
    }

    /**
     * Lista os consumos não excluídos da etapa, do mais recente para o mais antigo.
     *
     * @param etapaId id da etapa
     * @return consumos da etapa
     */
    public List<ConsumoDTO> listarPorEtapa(String etapaId) {
        return consultar(qb -> {
            qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false).and().eq(Consumo.COLUNA_ETAPA, arg(etapaId));
            ordenar(qb);
        });
    }

    /**
     * Lista os consumos não excluídos de todas as etapas não excluídas da obra (junção com {@code etapa}),
     * do mais recente para o mais antigo.
     *
     * @param obraId id da obra
     * @return consumos da obra
     */
    public List<ConsumoDTO> listarPorObra(String obraId) {
        return consultar(qb -> {
            QueryBuilder<Etapa, String> etapas = banco.dao(Etapa.class).queryBuilder();
            etapas.where().eq(Etapa.COLUNA_OBRA, arg(obraId)).and().eq(EntidadeBase.COLUNA_EXCLUIDO, false);
            qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false);
            qb.join(etapas);
            ordenar(qb);
        });
    }

    /**
     * Lista os consumos não excluídos do material.
     *
     * @param materialId id do material
     * @return consumos do material
     */
    public List<ConsumoDTO> listarPorMaterial(String materialId) {
        return consultar(qb -> {
            qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false).and().eq(Consumo.COLUNA_MATERIAL, arg(materialId));
            ordenar(qb);
        });
    }

    @Override
    protected void ordenar(QueryBuilder<Consumo, String> qb) throws SQLException {
        qb.orderBy(Consumo.COLUNA_DATA, false);
    }

    @Override
    protected ConsumoDTO prepararInsercao(ConsumoDTO novo) {
        MaterialDTO material = validar(novo);
        return comCusto(novo, material.custoUnitario());
    }

    @Override
    protected ConsumoDTO prepararAtualizacao(ConsumoDTO novo, ConsumoDTO atual) {
        MaterialDTO material = validar(novo);
        BigDecimal custo = Objects.equals(novo.materialId(), atual.materialId())
                ? atual.custoUnitarioNaData()
                : material.custoUnitario();
        return comCusto(novo, custo);
    }

    /** Valida os campos (o custo é preenchido depois) e devolve o material referenciado. */
    private MaterialDTO validar(ConsumoDTO consumo) {
        RegrasConsumo.validar(comCusto(consumo, BigDecimal.ZERO), hoje());
        MaterialDTO material = exigir(repositorios.materiais().buscarPorId(consumo.materialId()),
                NomesEntidade.MATERIAL, consumo.materialId());
        exigir(repositorios.etapas().buscarPorId(consumo.etapaId()), NomesEntidade.ETAPA, consumo.etapaId());
        return material;
    }

    private static ConsumoDTO comCusto(ConsumoDTO c, BigDecimal custo) {
        return new ConsumoDTO(c.id(), c.criadoEm(), c.atualizadoEm(), c.excluido(), c.materialId(), c.etapaId(),
                c.data(), c.quantidade(), custo);
    }
}
