package br.ufg.inf.canteiro.comum.json;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Cria o {@link Gson} usado em todo o projeto para DTOs e eventos.
 *
 * <p>Formatos: {@link Instant} em ISO-8601 UTC ({@code 2026-12-02T13:48:00Z}), {@link LocalDate} em
 * {@code yyyy-MM-dd} e {@link BigDecimal} como texto ({@code "12.50"}), para não perder escala nem passar por
 * ponto flutuante. Campos nulos são escritos explicitamente.</p>
 */
public final class GsonFactory {

    private static final Gson PADRAO = criar();

    private GsonFactory() {
    }

    /**
     * Cria uma nova instância configurada.
     *
     * @return {@code Gson} com os adaptadores do projeto
     */
    public static Gson criar() {
        return new GsonBuilder()
                .registerTypeAdapter(Instant.class, new InstantAdapter().nullSafe())
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapter().nullSafe())
                .registerTypeAdapter(BigDecimal.class, new BigDecimalAdapter().nullSafe())
                .serializeNulls()
                .disableHtmlEscaping()
                .create();
    }

    /**
     * Devolve uma instância compartilhada ({@code Gson} é seguro para uso concorrente).
     *
     * @return {@code Gson} com os adaptadores do projeto
     */
    public static Gson padrao() {
        return PADRAO;
    }

    private static final class InstantAdapter extends TypeAdapter<Instant> {
        @Override
        public void write(JsonWriter out, Instant valor) throws IOException {
            out.value(valor.toString());
        }

        @Override
        public Instant read(JsonReader in) throws IOException {
            String texto = in.nextString();
            try {
                return Instant.parse(texto);
            } catch (DateTimeParseException e) {
                throw new JsonParseException("Instante inválido: " + texto, e);
            }
        }
    }

    private static final class LocalDateAdapter extends TypeAdapter<LocalDate> {
        @Override
        public void write(JsonWriter out, LocalDate valor) throws IOException {
            out.value(valor.toString());
        }

        @Override
        public LocalDate read(JsonReader in) throws IOException {
            String texto = in.nextString();
            try {
                return LocalDate.parse(texto);
            } catch (DateTimeParseException e) {
                throw new JsonParseException("Data inválida: " + texto, e);
            }
        }
    }

    private static final class BigDecimalAdapter extends TypeAdapter<BigDecimal> {
        @Override
        public void write(JsonWriter out, BigDecimal valor) throws IOException {
            out.value(valor.toPlainString());
        }

        @Override
        public BigDecimal read(JsonReader in) throws IOException {
            // aceita texto (formato do projeto) e número (tolerância a clientes externos)
            String texto = in.peek() == JsonToken.NUMBER ? in.nextString() : in.nextString().strip();
            try {
                return new BigDecimal(texto);
            } catch (NumberFormatException e) {
                throw new JsonParseException("Decimal inválido: " + texto, e);
            }
        }
    }
}
