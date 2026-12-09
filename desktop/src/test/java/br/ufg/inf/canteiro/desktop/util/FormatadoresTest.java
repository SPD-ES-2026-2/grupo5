package br.ufg.inf.canteiro.desktop.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Formatadores pt-BR")
class FormatadoresTest {

    private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");

    @Test
    @DisplayName("formata datas como dd/MM/yyyy e vazio para nulo")
    void deveFormatarDataQuandoInformada() {
        assertThat(Formatadores.data(LocalDate.of(2026, 3, 7))).isEqualTo("07/03/2026");
        assertThat(Formatadores.data(null)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"07/03/2026, 2026-03-07", "7/3/2026, 2026-03-07", "' 31/12/2026 ', 2026-12-31"})
    @DisplayName("lê datas digitadas com ou sem zero à esquerda")
    void deveLerDataQuandoTextoValido(String texto, LocalDate esperada) {
        assertThat(Formatadores.lerData(texto)).isEqualTo(esperada);
    }

    @ParameterizedTest
    @ValueSource(strings = {"31/02/2026", "2026-03-07", "abc", "12/13/2026"})
    @DisplayName("recusa datas inválidas com mensagem em português")
    void deveRecusarDataQuandoTextoInvalido(String texto) {
        assertThatThrownBy(() -> Formatadores.lerData(texto)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("dd/mm/aaaa");
        assertThat(Formatadores.lerData("  ")).isNull();
    }

    @Test
    @DisplayName("formata moeda como R$ 1.234,56 (com sinal e vazio para nulo)")
    void deveFormatarMoedaQuandoInformada() {
        assertThat(Formatadores.moeda(new BigDecimal("1234.56"))).isEqualTo("R$ 1.234,56");
        assertThat(Formatadores.moeda(new BigDecimal("0"))).isEqualTo("R$ 0,00");
        assertThat(Formatadores.moeda(new BigDecimal("1234567.5"))).isEqualTo("R$ 1.234.567,50");
        assertThat(Formatadores.moeda(new BigDecimal("-35.9"))).isEqualTo("-R$ 35,90");
        assertThat(Formatadores.moeda(null)).isEmpty();
        assertThat(Formatadores.decimal2(new BigDecimal("1234.5"))).isEqualTo("1.234,50");
    }

    @Test
    @DisplayName("formata quantidades com vírgula e até 3 casas")
    void deveFormatarQuantidadeQuandoInformada() {
        assertThat(Formatadores.quantidade(new BigDecimal("12.500"))).isEqualTo("12,5");
        assertThat(Formatadores.quantidade(new BigDecimal("1234.125"))).isEqualTo("1.234,125");
        assertThat(Formatadores.quantidade(new BigDecimal("3"))).isEqualTo("3");
        assertThat(Formatadores.percentual(45)).isEqualTo("45%");
    }

    @ParameterizedTest
    @CsvSource({"'1.234,56', 1234.56", "'1234,5', 1234.5", "12.5, 12.5", "'R$ 35,90', 35.90", "'1.234.567', 1234567",
            "10, 10", "'-3,25', -3.25"})
    @DisplayName("lê números no padrão brasileiro (vírgula decimal, ponto de milhar)")
    void deveLerDecimalQuandoTextoValido(String texto, BigDecimal esperado) {
        assertThat(Formatadores.lerDecimal(texto)).isEqualByComparingTo(esperado);
    }

    @Test
    @DisplayName("recusa números inválidos e devolve nulo para vazio")
    void deveRecusarDecimalQuandoTextoInvalido() {
        assertThatThrownBy(() -> Formatadores.lerDecimal("12,3,4")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Formatadores.lerDecimal("abc")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("vírgula");
        assertThat(Formatadores.lerDecimal("")).isNull();
        assertThat(Formatadores.lerInteiro(" 42 ")).isEqualTo(42);
        assertThat(Formatadores.lerInteiro(null)).isNull();
        assertThatThrownBy(() -> Formatadores.lerInteiro("4,2")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("formata e lê data/hora no fuso informado")
    void deveFormatarDataHoraQuandoInformada() {
        Instant instante = Instant.parse("2026-12-02T13:05:00Z");

        assertThat(Formatadores.dataHora(instante, BRASILIA)).isEqualTo("02/12/2026 10:05");
        assertThat(Formatadores.hora(instante, BRASILIA)).isEqualTo("10:05");
        assertThat(Formatadores.lerHora("8:30")).isEqualTo(LocalTime.of(8, 30));
        assertThat(Formatadores.instante(LocalDate.of(2026, 12, 2), LocalTime.of(10, 5), BRASILIA)).isEqualTo(instante);
        assertThatThrownBy(() -> Formatadores.lerHora("25:00")).isInstanceOf(IllegalArgumentException.class);
        assertThat(Formatadores.dataHora(null, BRASILIA)).isEmpty();
    }

    @Test
    @DisplayName("aplica e remove máscaras de CPF e telefone")
    void deveAplicarMascarasQuandoDigitos() {
        assertThat(Formatadores.cpf("52998224725")).isEqualTo("529.982.247-25");
        assertThat(Formatadores.cpf("123")).isEqualTo("123");
        assertThat(Formatadores.cpf(null)).isEmpty();
        assertThat(Formatadores.telefone("6232221111")).isEqualTo("(62) 3222-1111");
        assertThat(Formatadores.telefone("62988887777")).isEqualTo("(62) 98888-7777");
        assertThat(Formatadores.telefone(null)).isEmpty();
        assertThat(Formatadores.somenteDigitos("(62) 98888-7777")).isEqualTo("62988887777");
        assertThat(Formatadores.somenteDigitos("abc")).isNull();
        assertThat(Formatadores.textoOuNulo("  x ")).isEqualTo("x");
        assertThat(Formatadores.textoOuNulo("   ")).isNull();
    }

    @Test
    @DisplayName("converte datas do DatePicker e descreve os eventos pendentes")
    void deveConverterDatasEDescreverPendentes() {
        var conversor = Formatadores.conversorData();

        assertThat(conversor.toString(LocalDate.of(2026, 1, 2))).isEqualTo("02/01/2026");
        assertThat(conversor.fromString("2/1/2026")).isEqualTo(LocalDate.of(2026, 1, 2));
        assertThat(conversor.fromString("xx")).isNull();
        assertThat(Formatadores.pendentes(0)).isEqualTo("Nenhum evento pendente");
        assertThat(Formatadores.pendentes(1)).isEqualTo("1 evento pendente");
        assertThat(Formatadores.pendentes(3)).isEqualTo("3 eventos pendentes");
    }

    @Test
    @DisplayName("descreve as alterações recebidas do escritório")
    void deveDescreverRecebidas() {
        assertThat(Formatadores.recebidas(0)).isEmpty();
        assertThat(Formatadores.recebidas(1)).isEqualTo("1 alteração recebida do escritório");
        assertThat(Formatadores.recebidas(4)).isEqualTo("4 alterações recebidas do escritório");
    }
}
