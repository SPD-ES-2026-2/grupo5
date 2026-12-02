package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.RegrasMaterial;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.orm.mapper.MaterialMapper;
import br.ufg.inf.canteiro.orm.modelo.EntidadeBase;
import br.ufg.inf.canteiro.orm.modelo.Material;
import com.j256.ormlite.stmt.QueryBuilder;

import java.sql.SQLException;

/**
 * Repositório de materiais.
 *
 * <p>Antes de gravar: valida com {@link RegrasMaterial#validar} e exige o par (nome normalizado, unidade) único
 * entre os materiais não excluídos ({@link RegrasMaterial#validarUnicidade}; verificação só no repositório, pois a
 * normalização é feita em Java). A exclusão é proibida se houver consumos não excluídos do material.
 * Reajustar o custo não altera consumos já lançados (eles guardam um snapshot).</p>
 */
public class RepositorioMaterial extends RepositorioBase<Material, MaterialDTO> {

    RepositorioMaterial(Repositorios repositorios) {
        super(repositorios, Material.class, MaterialDTO.class, NomesEntidade.MATERIAL, MaterialMapper::paraDTO,
                MaterialMapper::paraEntidade);
    }

    @Override
    protected void ordenar(QueryBuilder<Material, String> qb) throws SQLException {
        qb.orderBy(Material.COLUNA_NOME, true);
    }

    @Override
    protected MaterialDTO prepararInsercao(MaterialDTO novo) {
        return validar(novo);
    }

    @Override
    protected MaterialDTO prepararAtualizacao(MaterialDTO novo, MaterialDTO atual) {
        return validar(novo);
    }

    @Override
    protected void verificarExclusao(MaterialDTO atual) {
        if (!repositorios.consumos().listarPorMaterial(atual.id()).isEmpty()) {
            throw new RegraDeNegocioException("O material " + atual.nome() + " possui consumos lançados e não pode "
                    + "ser excluído.");
        }
    }

    private MaterialDTO validar(MaterialDTO material) {
        RegrasMaterial.validar(material);
        RegrasMaterial.validarUnicidade(material, consultar(qb -> qb.where()
                .eq(EntidadeBase.COLUNA_EXCLUIDO, false).and().eq(Material.COLUNA_UNIDADE, material.unidade())));
        return material;
    }
}
