package br.ufg.inf.canteiro.api.mapper;

import br.ufg.inf.canteiro.api.documento.FuncionarioDocumento;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;

/**
 * Converte {@link FuncionarioDocumento} ↔ {@link FuncionarioDTO}.
 */
public final class FuncionarioMapper {

    private FuncionarioMapper() {
    }

    /**
     * Converte o documento em DTO.
     *
     * @param doc documento do funcionário
     * @return DTO equivalente
     */
    public static FuncionarioDTO paraDTO(FuncionarioDocumento doc) {
        return new FuncionarioDTO(doc.getId(), doc.getCriadoEm(), doc.getAtualizadoEm(), doc.isExcluido(),
                doc.getNome(), doc.getCpf(), doc.getFuncao(), doc.getTelefone(), doc.isAtivo());
    }

    /**
     * Converte o DTO em documento.
     *
     * @param dto DTO do funcionário
     * @return documento equivalente
     */
    public static FuncionarioDocumento paraDocumento(FuncionarioDTO dto) {
        FuncionarioDocumento doc = MapperBase.comuns(dto, new FuncionarioDocumento());
        doc.setNome(dto.nome());
        doc.setCpf(dto.cpf());
        doc.setFuncao(dto.funcao());
        doc.setTelefone(dto.telefone());
        doc.setAtivo(dto.ativo());
        return doc;
    }
}
