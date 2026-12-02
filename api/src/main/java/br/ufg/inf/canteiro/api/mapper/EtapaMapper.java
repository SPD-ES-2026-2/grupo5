package br.ufg.inf.canteiro.api.mapper;

import br.ufg.inf.canteiro.api.documento.EtapaDocumento;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;

/**
 * Converte {@link EtapaDocumento} ↔ {@link EtapaDTO}.
 */
public final class EtapaMapper {

    private EtapaMapper() {
    }

    /**
     * Converte o documento em DTO.
     *
     * @param doc documento da etapa
     * @return DTO equivalente
     */
    public static EtapaDTO paraDTO(EtapaDocumento doc) {
        return new EtapaDTO(doc.getId(), doc.getCriadoEm(), doc.getAtualizadoEm(), doc.isExcluido(), doc.getObraId(),
                doc.getNome(), doc.getOrdem(), doc.getDataInicioPrevista(), doc.getDataFimPrevista(),
                doc.getPercentualConcluido(), doc.getStatus());
    }

    /**
     * Converte o DTO em documento.
     *
     * @param dto DTO da etapa
     * @return documento equivalente
     */
    public static EtapaDocumento paraDocumento(EtapaDTO dto) {
        EtapaDocumento doc = MapperBase.comuns(dto, new EtapaDocumento());
        doc.setObraId(dto.obraId());
        doc.setNome(dto.nome());
        doc.setOrdem(dto.ordem());
        doc.setDataInicioPrevista(dto.dataInicioPrevista());
        doc.setDataFimPrevista(dto.dataFimPrevista());
        doc.setPercentualConcluido(dto.percentualConcluido());
        doc.setStatus(dto.status());
        return doc;
    }
}
