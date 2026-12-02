package br.ufg.inf.canteiro.orm;

/**
 * Falha técnica de acesso ao banco SQLite (erro de SQL, arquivo inacessível, restrição violada no banco).
 *
 * <p>Embrulha a {@link java.sql.SQLException} do JDBC/ORMLite numa exceção não verificada. Erros de domínio
 * continuam sendo as exceções de {@code comum} ({@code ValidacaoException}, {@code RegraDeNegocioException},
 * {@code EntidadeNaoEncontradaException}); esta indica um problema de infraestrutura ou uma escrita que o
 * próprio banco recusou (ex.: índice único parcial ou chave estrangeira).</p>
 */
public class PersistenciaException extends RuntimeException {

    /**
     * Cria a exceção com mensagem e causa.
     *
     * @param mensagem descrição do que falhou
     * @param causa    exceção original
     */
    public PersistenciaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
