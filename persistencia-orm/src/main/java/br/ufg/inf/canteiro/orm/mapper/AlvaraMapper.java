package br.ufg.inf.canteiro.orm.mapper;

import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.orm.modelo.Alvara;
import br.ufg.inf.canteiro.orm.modelo.Obra;

/**
 * Converte {@link Alvara} ↔ {@link AlvaraDTO}.
 */
public final class AlvaraMapper {

    private AlvaraMapper() {
    }

    /**
     * Converte a entidade em DTO.
     *
     * @param e entidade
     * @return DTO com os mesmos valores ({@code obraId} = id da obra referenciada)
     */
    public static AlvaraDTO paraDTO(Alvara e) {
        return new AlvaraDTO(e.getId(), e.getCriadoEm(), e.getAtualizadoEm(), e.isExcluido(), e.getObraId(),
                e.getNumero(), e.getOrgaoEmissor(), e.getDataEmissao(), e.getDataValidade());
    }

    /**
     * Converte o DTO em entidade; a obra é uma referência só com o id.
     *
     * @param d DTO
     * @return entidade com os mesmos valores
     */
    public static Alvara paraEntidade(AlvaraDTO d) {
        Alvara e = new Alvara();
        e.setId(d.id());
        e.setCriadoEm(d.criadoEm());
        e.setAtualizadoEm(d.atualizadoEm());
        e.setExcluido(d.excluido());
        e.setObra(Obra.referencia(d.obraId()));
        e.setNumero(d.numero());
        e.setOrgaoEmissor(d.orgaoEmissor());
        e.setDataEmissao(d.dataEmissao());
        e.setDataValidade(d.dataValidade());
        return e;
    }
}
