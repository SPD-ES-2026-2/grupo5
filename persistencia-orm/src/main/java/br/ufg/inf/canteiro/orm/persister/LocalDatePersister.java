package br.ufg.inf.canteiro.orm.persister;

import com.j256.ormlite.field.FieldType;
import com.j256.ormlite.field.SqlType;
import com.j256.ormlite.field.types.StringType;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Grava {@link LocalDate} como texto ISO-8601 ({@code yyyy-MM-dd}, ex.: {@code 2026-12-02}).
 *
 * <p>Nesse formato a comparação de texto equivale à comparação de datas, então consultas como
 * {@code data_inicio <= ?} funcionam direto no SQLite.</p>
 */
public final class LocalDatePersister extends StringType {

    private static final LocalDatePersister SINGLETON = new LocalDatePersister();

    private LocalDatePersister() {
        super(SqlType.STRING, new Class<?>[] {LocalDate.class});
    }

    /**
     * Devolve a instância única (exigência do ORMLite para {@code persisterClass}).
     *
     * @return o persister
     */
    public static LocalDatePersister getSingleton() {
        return SINGLETON;
    }

    /**
     * Converte o valor Java no argumento SQL.
     *
     * @param fieldType  campo mapeado
     * @param javaObject {@link LocalDate} a gravar
     * @return texto {@code yyyy-MM-dd}
     */
    @Override
    public Object javaToSqlArg(FieldType fieldType, Object javaObject) {
        return javaObject == null ? null : javaObject.toString();
    }

    /**
     * Converte o valor lido do banco no objeto Java.
     *
     * @param fieldType campo mapeado
     * @param sqlArg    texto lido
     * @param columnPos posição da coluna
     * @return {@link LocalDate} correspondente
     * @throws SQLException se o texto gravado não for uma data válida
     */
    @Override
    public Object sqlArgToJava(FieldType fieldType, Object sqlArg, int columnPos) throws SQLException {
        if (sqlArg == null) {
            return null;
        }
        try {
            return LocalDate.parse((String) sqlArg);
        } catch (DateTimeParseException e) {
            throw new SQLException("Data inválida na coluna " + fieldType.getColumnName() + ": " + sqlArg, e);
        }
    }
}
