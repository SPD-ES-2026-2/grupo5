package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.Exemplos;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegrasAlvaraTest {

    private static final LocalDate HOJE = Exemplos.HOJE;

    @ParameterizedTest(name = "validade em {0} dias → {1}")
    @CsvSource({"31,VIGENTE", "365,VIGENTE", "30,A_VENCER", "1,A_VENCER", "0,A_VENCER", "-1,VENCIDO"})
    @DisplayName("calcula a situação pela distância até a validade (limite de 30 dias inclusive)")
    void deveCalcularSituacaoQuandoValidadeVaria(int diasAteValidade, SituacaoAlvara esperada) {
        AlvaraDTO alvara = Exemplos.alvara(Exemplos.id(), HOJE.plusDays(diasAteValidade));

        assertThat(RegrasAlvara.situacao(alvara, HOJE)).isEqualTo(esperada);
    }

    @Test
    @DisplayName("sem alvará ou alvará excluído resulta em SEM_ALVARA")
    void deveRetornarSemAlvaraQuandoNuloOuExcluido() {
        AlvaraDTO a = Exemplos.alvara(Exemplos.id(), HOJE.plusDays(100));
        AlvaraDTO excluido = new AlvaraDTO(a.id(), a.criadoEm(), a.atualizadoEm(), true, a.obraId(), a.numero(),
                a.orgaoEmissor(), a.dataEmissao(), a.dataValidade());

        assertThat(RegrasAlvara.situacao(null, HOJE)).isEqualTo(SituacaoAlvara.SEM_ALVARA);
        assertThat(RegrasAlvara.situacao(excluido, HOJE)).isEqualTo(SituacaoAlvara.SEM_ALVARA);
    }

    @Test
    @DisplayName("rejeita validade igual à emissão e campos ausentes")
    void deveRejeitarQuandoCamposInvalidos() {
        AlvaraDTO alvara = new AlvaraDTO(null, null, null, false, "nao-e-uuid", "", "SEPLANH",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1));

        assertThatThrownBy(() -> RegrasAlvara.validar(alvara))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsOnlyKeys("obraId", "numero", "dataValidade"));
    }
}
