package br.ufg.inf.canteiro.orm.mapper;

import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.orm.modelo.Obra;

/**
 * Converte {@link Obra} ↔ {@link ObraDTO}.
 */
public final class ObraMapper {

    private ObraMapper() {
    }

    /**
     * Converte a entidade em DTO.
     *
     * @param e entidade
     * @return DTO com os mesmos valores
     */
    public static ObraDTO paraDTO(Obra e) {
        return new ObraDTO(e.getId(), e.getCriadoEm(), e.getAtualizadoEm(), e.isExcluido(), e.getNome(),
                e.getEndereco(), e.getCidade(), e.getUf(), e.getResponsavelTecnico(), e.getDataInicio(),
                e.getDataPrevistaFim(), e.getStatus());
    }

    /**
     * Converte o DTO em entidade (nova instância, sem coleções carregadas).
     *
     * @param d DTO
     * @return entidade com os mesmos valores
     */
    public static Obra paraEntidade(ObraDTO d) {
        Obra e = new Obra();
        e.setId(d.id());
        e.setCriadoEm(d.criadoEm());
        e.setAtualizadoEm(d.atualizadoEm());
        e.setExcluido(d.excluido());
        e.setNome(d.nome());
        e.setEndereco(d.endereco());
        e.setCidade(d.cidade());
        e.setUf(d.uf());
        e.setResponsavelTecnico(d.responsavelTecnico());
        e.setDataInicio(d.dataInicio());
        e.setDataPrevistaFim(d.dataPrevistaFim());
        e.setStatus(d.status());
        return e;
    }
}
