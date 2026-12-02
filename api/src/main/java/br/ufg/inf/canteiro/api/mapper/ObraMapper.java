package br.ufg.inf.canteiro.api.mapper;

import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;

/**
 * Converte {@link ObraDocumento} ↔ {@link ObraDTO}. O alvará embutido é tratado por {@link AlvaraMapper}.
 */
public final class ObraMapper {

    private ObraMapper() {
    }

    /**
     * Converte o documento em DTO (sem o alvará, que é uma entidade à parte no domínio).
     *
     * @param doc documento da obra
     * @return DTO equivalente
     */
    public static ObraDTO paraDTO(ObraDocumento doc) {
        return new ObraDTO(doc.getId(), doc.getCriadoEm(), doc.getAtualizadoEm(), doc.isExcluido(), doc.getNome(),
                doc.getEndereco(), doc.getCidade(), doc.getUf(), doc.getResponsavelTecnico(), doc.getDataInicio(),
                doc.getDataPrevistaFim(), doc.getStatus());
    }

    /**
     * Cria um documento novo a partir do DTO, sem alvará.
     *
     * @param dto DTO da obra
     * @return documento equivalente
     */
    public static ObraDocumento paraDocumento(ObraDTO dto) {
        ObraDocumento doc = MapperBase.comuns(dto, new ObraDocumento());
        doc.setNome(dto.nome());
        doc.setEndereco(dto.endereco());
        doc.setCidade(dto.cidade());
        doc.setUf(dto.uf());
        doc.setResponsavelTecnico(dto.responsavelTecnico());
        doc.setDataInicio(dto.dataInicio());
        doc.setDataPrevistaFim(dto.dataPrevistaFim());
        doc.setStatus(dto.status());
        return doc;
    }
}
