package br.ufg.inf.canteiro.comum.evento;

/**
 * Operação de CRUD propagada pelo evento (campo {@code operation}).
 */
public enum TipoOperacao {
    /** Registro criado. */
    CREATE,
    /** Registro alterado. */
    UPDATE,
    /** Registro excluído logicamente; o DTO viaja com {@code excluido = true}. */
    DELETE
}
