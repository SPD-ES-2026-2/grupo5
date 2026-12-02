package br.ufg.inf.canteiro.orm.mapper;

import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.orm.modelo.Material;

/**
 * Converte {@link Material} ↔ {@link MaterialDTO}.
 */
public final class MaterialMapper {

    private MaterialMapper() {
    }

    /**
     * Converte a entidade em DTO.
     *
     * @param e entidade
     * @return DTO com os mesmos valores
     */
    public static MaterialDTO paraDTO(Material e) {
        return new MaterialDTO(e.getId(), e.getCriadoEm(), e.getAtualizadoEm(), e.isExcluido(), e.getNome(),
                e.getUnidade(), e.getCustoUnitario());
    }

    /**
     * Converte o DTO em entidade (nova instância, sem coleções carregadas).
     *
     * @param d DTO
     * @return entidade com os mesmos valores
     */
    public static Material paraEntidade(MaterialDTO d) {
        Material e = new Material();
        e.setId(d.id());
        e.setCriadoEm(d.criadoEm());
        e.setAtualizadoEm(d.atualizadoEm());
        e.setExcluido(d.excluido());
        e.setNome(d.nome());
        e.setUnidade(d.unidade());
        e.setCustoUnitario(d.custoUnitario());
        return e;
    }
}
