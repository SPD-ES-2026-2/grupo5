package br.ufg.inf.canteiro.api.mapper;

import br.ufg.inf.canteiro.api.documento.MaterialDocumento;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;

/**
 * Converte {@link MaterialDocumento} ↔ {@link MaterialDTO}.
 */
public final class MaterialMapper {

    private MaterialMapper() {
    }

    /**
     * Converte o documento em DTO.
     *
     * @param doc documento do material
     * @return DTO equivalente
     */
    public static MaterialDTO paraDTO(MaterialDocumento doc) {
        return new MaterialDTO(doc.getId(), doc.getCriadoEm(), doc.getAtualizadoEm(), doc.isExcluido(), doc.getNome(),
                doc.getUnidade(), doc.getCustoUnitario());
    }

    /**
     * Converte o DTO em documento.
     *
     * @param dto DTO do material
     * @return documento equivalente
     */
    public static MaterialDocumento paraDocumento(MaterialDTO dto) {
        MaterialDocumento doc = MapperBase.comuns(dto, new MaterialDocumento());
        doc.setNome(dto.nome());
        doc.setUnidade(dto.unidade());
        doc.setCustoUnitario(dto.custoUnitario());
        return doc;
    }
}
