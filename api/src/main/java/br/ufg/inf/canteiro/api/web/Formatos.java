package br.ufg.inf.canteiro.api.web;

/**
 * Expressões regulares de formato usadas na Bean Validation dos registros de requisição.
 */
final class Formatos {

    /** UUID em texto (8-4-4-4-12 dígitos hexadecimais). */
    static final String UUID = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";
    /** Mensagem para UUID inválido. */
    static final String MSG_UUID = "deve ser um UUID";
    /** Mensagem para campo obrigatório. */
    static final String MSG_OBRIGATORIO = "é obrigatório";

    private Formatos() {
    }
}
