package br.ufg.inf.canteiro.api.mapper;

import br.ufg.inf.canteiro.api.documento.OcorrenciaDocumento;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;

/**
 * Converte {@link OcorrenciaDocumento} ↔ {@link OcorrenciaDTO}.
 */
public final class OcorrenciaMapper {

    private OcorrenciaMapper() {
    }

    /**
     * Converte o documento em DTO.
     *
     * @param doc documento da ocorrência
     * @return DTO equivalente
     */
    public static OcorrenciaDTO paraDTO(OcorrenciaDocumento doc) {
        return new OcorrenciaDTO(doc.getId(), doc.getCriadoEm(), doc.getAtualizadoEm(), doc.isExcluido(),
                doc.getEtapaId(), doc.getDataHora(), doc.getTipo(), doc.getGravidade(), doc.getDescricao(),
                doc.getImpactoDias());
    }

    /**
     * Converte o DTO em documento.
     *
     * @param dto DTO da ocorrência
     * @return documento equivalente
     */
    public static OcorrenciaDocumento paraDocumento(OcorrenciaDTO dto) {
        OcorrenciaDocumento doc = MapperBase.comuns(dto, new OcorrenciaDocumento());
        doc.setEtapaId(dto.etapaId());
        doc.setDataHora(dto.dataHora());
        doc.setTipo(dto.tipo());
        doc.setGravidade(dto.gravidade());
        doc.setDescricao(dto.descricao());
        doc.setImpactoDias(dto.impactoDias());
        return doc;
    }
}
