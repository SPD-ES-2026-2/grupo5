package br.ufg.inf.canteiro.integrador;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PoliticaReprocessamentoTest {

    @Test
    @DisplayName("a política padrão permite 5 reprocessamentos com esperas crescentes")
    void deveTerCincoReprocessamentosQuandoPadrao() {
        PoliticaReprocessamento politica = PoliticaReprocessamento.padrao();

        assertThat(politica.maximoReprocessamentos()).isEqualTo(5);
        assertThat(politica.esperaAposFalhas(1)).isEqualTo(Duration.ofSeconds(1));
        assertThat(politica.esperaAposFalhas(5)).isEqualTo(Duration.ofMinutes(10));
        assertThat(politica.permiteNovaTentativa(5)).isTrue();
        assertThat(politica.permiteNovaTentativa(6)).isFalse();
        assertThat(politica.permiteNovaTentativa(0)).isFalse();
    }

    @Test
    @DisplayName("não há espera depois de esgotadas as tentativas")
    void deveRecusarEsperaQuandoTentativasEsgotadas() {
        PoliticaReprocessamento politica = new PoliticaReprocessamento(List.of(Duration.ofMillis(10)));

        assertThatThrownBy(() -> politica.esperaAposFalhas(2)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("exige ao menos uma espera e nenhuma negativa")
    void deveRecusarQuandoEsperasInvalidas() {
        assertThatThrownBy(() -> new PoliticaReprocessamento(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PoliticaReprocessamento(List.of(Duration.ofSeconds(-1))))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
