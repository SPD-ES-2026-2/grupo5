package br.ufg.inf.canteiro.orm.mapper;

import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.orm.modelo.Etapa;
import br.ufg.inf.canteiro.orm.modelo.Ocorrencia;

/**
 * Converte {@link Ocorrencia} ↔ {@link OcorrenciaDTO}.
 */
public final class OcorrenciaMapper {

    private OcorrenciaMapper() {
    }

    /**
     * Converte a entidade em DTO.
     *
     * @param e entidade
     * @return DTO com os mesmos valores ({@code etapaId} = id da etapa referenciada)
     */
    public static OcorrenciaDTO paraDTO(Ocorrencia e) {
        return new OcorrenciaDTO(e.getId(), e.getCriadoEm(), e.getAtualizadoEm(), e.isExcluido(), e.getEtapaId(),
                e.getDataHora(), e.getTipo(), e.getGravidade(), e.getDescricao(), e.getImpactoDias());
    }

    /**
     * Converte o DTO em entidade; a etapa é uma referência só com o id.
     *
     * @param d DTO
     * @return entidade com os mesmos valores
     */
    public static Ocorrencia paraEntidade(OcorrenciaDTO d) {
        Ocorrencia e = new Ocorrencia();
        e.setId(d.id());
        e.setCriadoEm(d.criadoEm());
        e.setAtualizadoEm(d.atualizadoEm());
        e.setExcluido(d.excluido());
        e.setEtapa(Etapa.referencia(d.etapaId()));
        e.setDataHora(d.dataHora());
        e.setTipo(d.tipo());
        e.setGravidade(d.gravidade());
        e.setDescricao(d.descricao());
        e.setImpactoDias(d.impactoDias());
        return e;
    }
}
