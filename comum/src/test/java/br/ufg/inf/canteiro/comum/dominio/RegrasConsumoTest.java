package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.Exemplos;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegrasConsumoTest {

    @ParameterizedTest(name = "{0} × {1} = {2}")
    @CsvSource({
            "1.000, 0.125, 0.12",   // 0,125 → empate, arredonda para o par (0,12)
            "1.000, 0.135, 0.14",   // 0,135 → empate, arredonda para o par (0,14)
            "3.333, 10.00, 33.33",
            "2.5, 35.90, 89.75",
            "0.001, 1.00, 0.00"})
    @DisplayName("calcula o custo total com arredondamento HALF_EVEN em 2 casas")
    void deveArredondarHalfEvenQuandoCalculaCustoTotal(String quantidade, String custo, String esperado) {
        BigDecimal total = RegrasConsumo.custoTotal(new BigDecimal(quantidade), new BigDecimal(custo));

        assertThat(total).isEqualTo(new BigDecimal(esperado));
        assertThat(total.scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("aceita um consumo válido")
    void deveAceitarQuandoConsumoValido() {
        ConsumoDTO consumo = Exemplos.consumo(Exemplos.id(), Exemplos.id(), "12.5", "35.90");
        assertThatCode(() -> RegrasConsumo.validar(consumo, Exemplos.HOJE)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("rejeita quantidade zero, mais de 3 casas e data futura")
    void deveRejeitarQuandoCamposInvalidos() {
        ConsumoDTO base = Exemplos.consumo(Exemplos.id(), Exemplos.id(), "1", "10.00");
        ConsumoDTO zero = new ConsumoDTO(base.id(), null, null, false, base.materialId(), base.etapaId(),
                Exemplos.HOJE.plusDays(1), BigDecimal.ZERO, base.custoUnitarioNaData());
        ConsumoDTO escala = new ConsumoDTO(base.id(), null, null, false, base.materialId(), base.etapaId(),
                Exemplos.HOJE, new BigDecimal("1.0001"), base.custoUnitarioNaData());

        assertThatThrownBy(() -> RegrasConsumo.validar(zero, Exemplos.HOJE))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsOnlyKeys("data", "quantidade"));
        assertThatThrownBy(() -> RegrasConsumo.validar(escala, Exemplos.HOJE))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsOnlyKeys("quantidade"));
    }
}
