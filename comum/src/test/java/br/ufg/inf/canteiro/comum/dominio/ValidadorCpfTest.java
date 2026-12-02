package br.ufg.inf.canteiro.comum.dominio;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ValidadorCpfTest {

    @ParameterizedTest
    @ValueSource(strings = {"52998224725", "11144477735", "12345678909"})
    @DisplayName("aceita CPFs com dígitos verificadores corretos")
    void deveAceitarQuandoDigitosConferem(String cpf) {
        assertThat(ValidadorCpf.valido(cpf)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"52998224724", "11144477736", "12345678900"})
    @DisplayName("rejeita CPFs com dígito verificador errado")
    void deveRejeitarQuandoDigitoVerificadorErrado(String cpf) {
        assertThat(ValidadorCpf.valido(cpf)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"00000000000", "11111111111", "99999999999"})
    @DisplayName("rejeita CPFs com todos os dígitos iguais")
    void deveRejeitarQuandoTodosDigitosIguais(String cpf) {
        assertThat(ValidadorCpf.valido(cpf)).isFalse();
    }

    @Test
    @DisplayName("aceita CPF com a máscara completa")
    void deveAceitarQuandoComMascara() {
        assertThat(ValidadorCpf.valido("529.982.247-25")).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"529.982.24725", "5299822472", "529982247250", "abc.def.ghi-jk"})
    @DisplayName("rejeita formatos incompletos ou com letras")
    void deveRejeitarQuandoFormatoInvalido(String cpf) {
        assertThat(ValidadorCpf.valido(cpf)).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @DisplayName("rejeita nulo e vazio")
    void deveRejeitarQuandoNuloOuVazio(String cpf) {
        assertThat(ValidadorCpf.valido(cpf)).isFalse();
    }

    @Test
    @DisplayName("normalizar remove pontos e traço")
    void deveRemoverMascaraQuandoNormaliza() {
        assertThat(ValidadorCpf.normalizar("529.982.247-25")).isEqualTo("52998224725");
        assertThat(ValidadorCpf.normalizar(null)).isNull();
    }
}
