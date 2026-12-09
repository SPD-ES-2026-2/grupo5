package br.ufg.inf.canteiro.desktop.util;

import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/**
 * Formatação e leitura de valores no padrão brasileiro: datas {@code dd/MM/yyyy}, moeda {@code R$ 1.234,56},
 * quantidades com vírgula decimal, CPF e telefone com máscara.
 *
 * <p>Os métodos {@code ler*} aceitam a entrada do usuário com ou sem máscara e lançam
 * {@link IllegalArgumentException} com uma mensagem em português quando o texto não pode ser interpretado.</p>
 */
public final class Formatadores {

    /** Locale brasileiro usado em toda a interface. */
    public static final Locale PT_BR = Locale.of("pt", "BR");

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu", PT_BR);
    private static final DateTimeFormatter DATA_LEITURA = DateTimeFormatter.ofPattern("d/M/uuuu", PT_BR)
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm", PT_BR);
    private static final DateTimeFormatter HORA_LEITURA = DateTimeFormatter.ofPattern("H:mm", PT_BR);
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm", PT_BR);

    private Formatadores() {
    }

    // ------------------------------------------------------------------ datas

    /**
     * Formata uma data como {@code dd/MM/yyyy}.
     *
     * @param data data (pode ser nula)
     * @return texto formatado, ou vazio se a data for nula
     */
    public static String data(LocalDate data) {
        return data == null ? "" : DATA.format(data);
    }

    /**
     * Interpreta uma data digitada como {@code dd/MM/yyyy} (aceita também {@code d/M/yyyy}).
     *
     * @param texto texto digitado (pode ser nulo ou vazio)
     * @return a data, ou {@code null} se o texto estiver vazio
     * @throws IllegalArgumentException se o texto não for uma data válida
     */
    public static LocalDate lerData(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.strip(), DATA_LEITURA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("data inválida; use o formato dd/mm/aaaa", e);
        }
    }

    /**
     * Formata um instante como {@code dd/MM/yyyy HH:mm} no fuso informado.
     *
     * @param instante instante (pode ser nulo)
     * @param fuso     fuso de exibição
     * @return texto formatado, ou vazio se o instante for nulo
     */
    public static String dataHora(Instant instante, ZoneId fuso) {
        return instante == null ? "" : DATA_HORA.format(instante.atZone(fuso));
    }

    /**
     * Formata a hora de um instante como {@code HH:mm} no fuso informado.
     *
     * @param instante instante (pode ser nulo)
     * @param fuso     fuso de exibição
     * @return texto formatado, ou vazio se o instante for nulo
     */
    public static String hora(Instant instante, ZoneId fuso) {
        return instante == null ? "" : HORA.format(instante.atZone(fuso));
    }

    /**
     * Interpreta uma hora digitada como {@code HH:mm}.
     *
     * @param texto texto digitado (pode ser nulo ou vazio)
     * @return a hora, ou {@code null} se o texto estiver vazio
     * @throws IllegalArgumentException se o texto não for uma hora válida
     */
    public static LocalTime lerHora(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(texto.strip(), HORA_LEITURA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("hora inválida; use o formato hh:mm", e);
        }
    }

    /**
     * Junta data e hora locais em um instante, no fuso informado.
     *
     * @param data data
     * @param hora hora
     * @param fuso fuso da data e da hora
     * @return o instante correspondente
     */
    public static Instant instante(LocalDate data, LocalTime hora, ZoneId fuso) {
        return LocalDateTime.of(data, hora).atZone(fuso).toInstant();
    }

    /**
     * Conversor de {@code DatePicker} no formato {@code dd/MM/yyyy}. Um texto inválido vira {@code null}
     * (a leitura estrita, com mensagem de erro, é feita por {@link LeitorFormulario}).
     *
     * @return conversor de datas brasileiro
     */
    public static StringConverter<LocalDate> conversorData() {
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate data) {
                return data(data);
            }

            @Override
            public LocalDate fromString(String texto) {
                try {
                    return lerData(texto);
                } catch (IllegalArgumentException e) {
                    return null;
                }
            }
        };
    }

    // ------------------------------------------------------------------ números

    /**
     * Formata um valor monetário como {@code R$ 1.234,56}.
     *
     * @param valor valor (pode ser nulo)
     * @return texto formatado, ou vazio se o valor for nulo
     */
    public static String moeda(BigDecimal valor) {
        if (valor == null) {
            return "";
        }
        String numero = formato("#,##0.00").format(valor.abs());
        return (valor.signum() < 0 ? "-R$ " : "R$ ") + numero;
    }

    /**
     * Formata um valor decimal com duas casas, sem símbolo de moeda ({@code 1.234,50}), para campos de edição.
     *
     * @param valor valor (pode ser nulo)
     * @return texto formatado, ou vazio se o valor for nulo
     */
    public static String decimal2(BigDecimal valor) {
        return valor == null ? "" : formato("#,##0.00").format(valor);
    }

    /**
     * Formata uma quantidade com até três casas decimais e vírgula ({@code 1.234,5}).
     *
     * @param valor quantidade (pode ser nula)
     * @return texto formatado, ou vazio se a quantidade for nula
     */
    public static String quantidade(BigDecimal valor) {
        return valor == null ? "" : formato("#,##0.###").format(valor);
    }

    /**
     * Formata um percentual inteiro ({@code 45%}).
     *
     * @param percentual percentual
     * @return texto formatado
     */
    public static String percentual(int percentual) {
        return percentual + "%";
    }

    /**
     * Interpreta um número digitado no padrão brasileiro. A vírgula é o separador decimal e o ponto, o de
     * milhar ({@code 1.234,56}); sem vírgula, um único ponto é aceito como separador decimal ({@code 12.5}).
     * O prefixo {@code R$} e espaços são ignorados.
     *
     * @param texto texto digitado (pode ser nulo ou vazio)
     * @return o número, ou {@code null} se o texto estiver vazio
     * @throws IllegalArgumentException se o texto não for um número
     */
    public static BigDecimal lerDecimal(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpo = texto.replace("R$", "").replace(" ", "").replace(" ", "").strip();
        String normalizado;
        if (limpo.contains(",")) {
            normalizado = limpo.replace(".", "").replace(',', '.');
        } else if (limpo.indexOf('.') != limpo.lastIndexOf('.')) {
            normalizado = limpo.replace(".", "");
        } else {
            normalizado = limpo;
        }
        if (!normalizado.matches("-?\\d+(\\.\\d+)?")) {
            throw new IllegalArgumentException("número inválido; use vírgula para decimais (ex.: 1.234,56)");
        }
        return new BigDecimal(normalizado);
    }

    /**
     * Interpreta um número inteiro digitado.
     *
     * @param texto texto digitado (pode ser nulo ou vazio)
     * @return o número, ou {@code null} se o texto estiver vazio
     * @throws IllegalArgumentException se o texto não for um inteiro
     */
    public static Integer lerInteiro(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(texto.strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("deve ser um número inteiro", e);
        }
    }

    // ------------------------------------------------------------------ textos e documentos

    /**
     * Remove tudo o que não for dígito.
     *
     * @param texto texto (pode ser nulo)
     * @return somente os dígitos, ou {@code null} se o texto for nulo ou não tiver dígitos
     */
    public static String somenteDigitos(String texto) {
        if (texto == null) {
            return null;
        }
        String digitos = texto.replaceAll("\\D", "");
        return digitos.isEmpty() ? null : digitos;
    }

    /**
     * Remove espaços nas pontas e transforma texto vazio em {@code null}.
     *
     * @param texto texto (pode ser nulo)
     * @return o texto aparado, ou {@code null} se ficar vazio
     */
    public static String textoOuNulo(String texto) {
        if (texto == null) {
            return null;
        }
        String aparado = texto.strip();
        return aparado.isEmpty() ? null : aparado;
    }

    /**
     * Aplica a máscara de CPF ({@code 123.456.789-09}) a 11 dígitos; outros textos voltam como vieram.
     *
     * @param cpf CPF sem máscara (pode ser nulo)
     * @return CPF com máscara, ou vazio se for nulo
     */
    public static String cpf(String cpf) {
        if (cpf == null) {
            return "";
        }
        if (!cpf.matches("\\d{11}")) {
            return cpf;
        }
        return cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-" + cpf.substring(9);
    }

    /**
     * Aplica a máscara de telefone: {@code (62) 3333-4444} (10 dígitos) ou {@code (62) 98888-7777} (11 dígitos).
     *
     * @param telefone telefone sem máscara (pode ser nulo)
     * @return telefone com máscara, ou vazio se for nulo
     */
    public static String telefone(String telefone) {
        if (telefone == null) {
            return "";
        }
        if (telefone.matches("\\d{10}")) {
            return "(" + telefone.substring(0, 2) + ") " + telefone.substring(2, 6) + "-" + telefone.substring(6);
        }
        if (telefone.matches("\\d{11}")) {
            return "(" + telefone.substring(0, 2) + ") " + telefone.substring(2, 7) + "-" + telefone.substring(7);
        }
        return telefone;
    }

    /**
     * Texto da quantidade de eventos pendentes de sincronização ("Nenhum evento pendente", "1 evento pendente",
     * "3 eventos pendentes").
     *
     * @param pendentes quantidade de eventos
     * @return texto para a barra de status
     */
    public static String pendentes(long pendentes) {
        if (pendentes <= 0) {
            return "Nenhum evento pendente";
        }
        return pendentes == 1 ? "1 evento pendente" : pendentes + " eventos pendentes";
    }

    /**
     * Texto do aviso de alterações recebidas do escritório ("1 alteração recebida do escritório",
     * "3 alterações recebidas do escritório").
     *
     * @param recebidas quantidade de alterações
     * @return texto do aviso (vazio se não houver alterações)
     */
    public static String recebidas(long recebidas) {
        if (recebidas <= 0) {
            return "";
        }
        return recebidas == 1 ? "1 alteração recebida do escritório"
                : recebidas + " alterações recebidas do escritório";
    }

    private static DecimalFormat formato(String padrao) {
        DecimalFormat formato = new DecimalFormat(padrao, DecimalFormatSymbols.getInstance(PT_BR));
        formato.setParseBigDecimal(true);
        return formato;
    }
}
