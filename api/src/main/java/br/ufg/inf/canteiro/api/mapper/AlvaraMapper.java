package br.ufg.inf.canteiro.api.mapper;

import br.ufg.inf.canteiro.api.documento.AlvaraEmbutido;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;

/**
 * Converte o subdocumento {@link AlvaraEmbutido} ↔ {@link AlvaraDTO}.
 *
 * <p>No MongoDB o alvará não guarda {@code obraId}: a referência é implícita (é o {@code _id} da obra que o
 * contém). Por isso a conversão para DTO recebe o id da obra.</p>
 */
public final class AlvaraMapper {

    private AlvaraMapper() {
    }

    /**
     * Converte o subdocumento em DTO.
     *
     * @param alvara subdocumento embutido na obra
     * @param obraId id da obra que contém o alvará
     * @return DTO equivalente
     */
    public static AlvaraDTO paraDTO(AlvaraEmbutido alvara, String obraId) {
        return new AlvaraDTO(alvara.getId(), alvara.getCriadoEm(), alvara.getAtualizadoEm(), alvara.isExcluido(),
                obraId, alvara.getNumero(), alvara.getOrgaoEmissor(), alvara.getDataEmissao(),
                alvara.getDataValidade());
    }

    /**
     * Converte o DTO no subdocumento a embutir na obra (o {@code obraId} é descartado).
     *
     * @param dto DTO do alvará
     * @return subdocumento equivalente
     */
    public static AlvaraEmbutido paraEmbutido(AlvaraDTO dto) {
        AlvaraEmbutido alvara = new AlvaraEmbutido();
        alvara.setId(dto.id());
        alvara.setCriadoEm(dto.criadoEm());
        alvara.setAtualizadoEm(dto.atualizadoEm());
        alvara.setExcluido(dto.excluido());
        alvara.setNumero(dto.numero());
        alvara.setOrgaoEmissor(dto.orgaoEmissor());
        alvara.setDataEmissao(dto.dataEmissao());
        alvara.setDataValidade(dto.dataValidade());
        return alvara;
    }
}
