package br.ufg.inf.canteiro.api.mapper;

import br.ufg.inf.canteiro.api.documento.DocumentoBase;
import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;

/**
 * Utilidades compartilhadas pelos mappers.
 */
final class MapperBase {

    private MapperBase() {
    }

    /**
     * Copia os campos comuns ({@code id}, carimbos de tempo, exclusão lógica) do DTO para o documento.
     */
    static <D extends DocumentoBase> D comuns(RegistroSincronizavel dto, D documento) {
        documento.setId(dto.id());
        documento.setCriadoEm(dto.criadoEm());
        documento.setAtualizadoEm(dto.atualizadoEm());
        documento.setExcluido(dto.excluido());
        return documento;
    }
}
