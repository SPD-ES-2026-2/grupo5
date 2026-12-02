package br.ufg.inf.canteiro.orm.persister;

import com.j256.ormlite.field.FieldType;
import com.j256.ormlite.field.SqlType;
import com.j256.ormlite.field.types.StringType;

import java.sql.SQLException;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;

/**
 * Grava {@link Instant} como texto ISO-8601 em UTC com exatamente 9 casas de fração de segundo
 * (ex.: {@code 2026-12-02T13:48:00.000000000Z}).
 *
 * <p>A largura fixa da fração é intencional: com {@link Instant#toString()} a fração tem tamanho variável e a
 * comparação de texto erra a ordem ({@code "…00Z"} viria depois de {@code "…00.5Z"}). Com 9 casas a ordem do
 * texto é a ordem cronológica e nenhuma precisão é perdida.</p>
 */
public final class InstantPersister extends StringType {

    private static final InstantPersister SINGLETON = new InstantPersister();

    private static final DateTimeFormatter FORMATO = new DateTimeFormatterBuilder().appendInstant(9).toFormatter();

    private InstantPersister() {
        super(SqlType.STRING, new Class<?>[] {Instant.class});
    }

    /**
     * Devolve a instância única (exigência do ORMLite para {@code persisterClass}).
     *
     * @return o persister
     */
    public static InstantPersister getSingleton() {
        return SINGLETON;
    }

    /**
     * Formata um instante no texto gravado no banco.
     *
     * @param instante instante (pode ser nulo)
     * @return texto ISO-8601 com 9 casas de fração, ou {@code null}
     */
    public static String formatar(Instant instante) {
        return instante == null ? null : FORMATO.format(instante);
    }

    /**
     * Converte o texto do banco de volta para {@link Instant}.
     *
     * @param texto texto ISO-8601 (pode ser nulo)
     * @return instante, ou {@code null}
     * @throws DateTimeParseException se o texto não for ISO-8601
     */
    public static Instant interpretar(String texto) {
        return texto == null ? null : Instant.parse(texto);
    }

    /**
     * Converte o valor Java no argumento SQL.
     *
     * @param fieldType  campo mapeado
     * @param javaObject {@link Instant} a gravar
     * @return texto ISO-8601
     */
    @Override
    public Object javaToSqlArg(FieldType fieldType, Object javaObject) {
        return formatar((Instant) javaObject);
    }

    /**
     * Converte o valor lido do banco no objeto Java.
     *
     * @param fieldType campo mapeado
     * @param sqlArg    texto lido
     * @param columnPos posição da coluna
     * @return {@link Instant} correspondente
     * @throws SQLException se o texto gravado não for um instante válido
     */
    @Override
    public Object sqlArgToJava(FieldType fieldType, Object sqlArg, int columnPos) throws SQLException {
        try {
            return interpretar((String) sqlArg);
        } catch (DateTimeParseException e) {
            throw new SQLException("Instante inválido na coluna " + fieldType.getColumnName() + ": " + sqlArg, e);
        }
    }
}
