package br.ufg.inf.canteiro.api.web;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Monta o cabeçalho {@code Location} das respostas 201.
 */
final class Localizacao {

    private Localizacao() {
    }

    /**
     * URI absoluta do recurso criado, relativa ao contexto da aplicação.
     *
     * @param caminho modelo do caminho (ex.: {@code /api/etapas/{id}})
     * @param id      identificador do recurso
     * @return URI do recurso
     */
    static URI de(String caminho, String id) {
        return ServletUriComponentsBuilder.fromCurrentContextPath().path(caminho).buildAndExpand(id).toUri();
    }
}
