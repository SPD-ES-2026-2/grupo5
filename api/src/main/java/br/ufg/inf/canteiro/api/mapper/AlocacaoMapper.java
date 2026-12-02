package br.ufg.inf.canteiro.api.mapper;

import br.ufg.inf.canteiro.api.documento.AlocacaoDocumento;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;

/**
 * Converte {@link AlocacaoDocumento} ↔ {@link AlocacaoDTO}.
 */
public final class AlocacaoMapper {

    private AlocacaoMapper() {
    }

    /**
     * Converte o documento em DTO.
     *
     * @param doc documento da alocação
     * @return DTO equivalente
     */
    public static AlocacaoDTO paraDTO(AlocacaoDocumento doc) {
        return new AlocacaoDTO(doc.getId(), doc.getCriadoEm(), doc.getAtualizadoEm(), doc.isExcluido(),
                doc.getFuncionarioId(), doc.getObraId(), doc.getFuncaoNaObra(), doc.getDataInicio(), doc.getDataFim());
    }

    /**
     * Converte o DTO em documento.
     *
     * @param dto DTO da alocação
     * @return documento equivalente
     */
    public static AlocacaoDocumento paraDocumento(AlocacaoDTO dto) {
        AlocacaoDocumento doc = MapperBase.comuns(dto, new AlocacaoDocumento());
        doc.setFuncionarioId(dto.funcionarioId());
        doc.setObraId(dto.obraId());
        doc.setFuncaoNaObra(dto.funcaoNaObra());
        doc.setDataInicio(dto.dataInicio());
        doc.setDataFim(dto.dataFim());
        return doc;
    }
}
