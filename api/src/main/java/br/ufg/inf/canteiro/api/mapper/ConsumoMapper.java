package br.ufg.inf.canteiro.api.mapper;

import br.ufg.inf.canteiro.api.documento.ConsumoDocumento;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;

/**
 * Converte {@link ConsumoDocumento} ↔ {@link ConsumoDTO}.
 */
public final class ConsumoMapper {

    private ConsumoMapper() {
    }

    /**
     * Converte o documento em DTO.
     *
     * @param doc documento do consumo
     * @return DTO equivalente
     */
    public static ConsumoDTO paraDTO(ConsumoDocumento doc) {
        return new ConsumoDTO(doc.getId(), doc.getCriadoEm(), doc.getAtualizadoEm(), doc.isExcluido(),
                doc.getMaterialId(), doc.getEtapaId(), doc.getData(), doc.getQuantidade(),
                doc.getCustoUnitarioNaData());
    }

    /**
     * Converte o DTO em documento.
     *
     * @param dto DTO do consumo
     * @return documento equivalente
     */
    public static ConsumoDocumento paraDocumento(ConsumoDTO dto) {
        ConsumoDocumento doc = MapperBase.comuns(dto, new ConsumoDocumento());
        doc.setMaterialId(dto.materialId());
        doc.setEtapaId(dto.etapaId());
        doc.setData(dto.data());
        doc.setQuantidade(dto.quantidade());
        doc.setCustoUnitarioNaData(dto.custoUnitarioNaData());
        return doc;
    }
}
