package br.ufg.inf.canteiro.orm.mapper;

import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.orm.modelo.Consumo;
import br.ufg.inf.canteiro.orm.modelo.Etapa;
import br.ufg.inf.canteiro.orm.modelo.Material;

/**
 * Converte {@link Consumo} ↔ {@link ConsumoDTO}.
 */
public final class ConsumoMapper {

    private ConsumoMapper() {
    }

    /**
     * Converte a entidade em DTO.
     *
     * @param e entidade
     * @return DTO com os mesmos valores ({@code materialId} e {@code etapaId} = ids das referências)
     */
    public static ConsumoDTO paraDTO(Consumo e) {
        return new ConsumoDTO(e.getId(), e.getCriadoEm(), e.getAtualizadoEm(), e.isExcluido(), e.getMaterialId(),
                e.getEtapaId(), e.getData(), e.getQuantidade(), e.getCustoUnitarioNaData());
    }

    /**
     * Converte o DTO em entidade; material e etapa são referências só com o id.
     *
     * @param d DTO
     * @return entidade com os mesmos valores
     */
    public static Consumo paraEntidade(ConsumoDTO d) {
        Consumo e = new Consumo();
        e.setId(d.id());
        e.setCriadoEm(d.criadoEm());
        e.setAtualizadoEm(d.atualizadoEm());
        e.setExcluido(d.excluido());
        e.setMaterial(Material.referencia(d.materialId()));
        e.setEtapa(Etapa.referencia(d.etapaId()));
        e.setData(d.data());
        e.setQuantidade(d.quantidade());
        e.setCustoUnitarioNaData(d.custoUnitarioNaData());
        return e;
    }
}
