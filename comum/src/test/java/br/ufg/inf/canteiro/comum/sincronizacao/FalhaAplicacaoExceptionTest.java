package br.ufg.inf.canteiro.comum.sincronizacao;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FalhaAplicacaoExceptionTest {

    @Test
    @DisplayName("falha recuperável guarda a mensagem e a causa")
    void deveSerRecuperavelQuandoCriadaComoRecuperavel() {
        IllegalStateException causa = new IllegalStateException("banco fora do ar");

        FalhaAplicacaoException falha = FalhaAplicacaoException.recuperavel("tente depois", causa);

        assertThat(falha.isRecuperavel()).isTrue();
        assertThat(falha).hasMessage("tente depois").hasCause(causa);
    }

    @Test
    @DisplayName("falha definitiva não é recuperável")
    void naoDeveSerRecuperavelQuandoDefinitiva() {
        FalhaAplicacaoException falha = FalhaAplicacaoException.definitiva("dados inválidos", null);

        assertThat(falha.isRecuperavel()).isFalse();
        assertThat(falha.getCause()).isNull();
    }
}
