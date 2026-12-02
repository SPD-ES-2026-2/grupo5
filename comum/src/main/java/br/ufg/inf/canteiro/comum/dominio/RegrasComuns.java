package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.erro.ColetorErros;

import java.util.UUID;

/**
 * Verificações compartilhadas pelas regras de todas as entidades.
 */
final class RegrasComuns {

    private RegrasComuns() {
    }

    /**
     * Se o id estiver presente, exige que seja um UUID em texto.
     */
    static void idOpcional(ColetorErros erros, String id) {
        if (id != null && !uuidValido(id)) {
            erros.erro("id", "deve ser um UUID");
        }
    }

    /**
     * Exige uma referência (chave estrangeira) presente e em formato UUID.
     */
    static void referencia(ColetorErros erros, String campo, String id) {
        if (id == null || id.isBlank()) {
            erros.erro(campo, "é obrigatório");
        } else if (!uuidValido(id)) {
            erros.erro(campo, "deve ser um UUID");
        }
    }

    static boolean uuidValido(String id) {
        try {
            return UUID.fromString(id).toString().equalsIgnoreCase(id);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
