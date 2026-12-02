package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.Exemplos;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegrasAlocacaoTest {

    private static final String FUNCIONARIO = Exemplos.id();
    private static final String OBRA = Exemplos.id();

    private static AlocacaoDTO alocacao(String obraId, String inicio, String fim) {
        return Exemplos.alocacao(FUNCIONARIO, obraId, LocalDate.parse(inicio), fim == null ? null : LocalDate.parse(fim));
    }

    @Test
    @DisplayName("duas alocações em aberto na mesma obra se sobrepõem")
    void deveDetectarSobreposicaoQuandoAbertaXAberta() {
        var existente = alocacao(OBRA, "2026-01-01", null);
        var nova = alocacao(OBRA, "2026-06-01", null);

        assertThat(RegrasAlocacao.haSobreposicao(nova, List.of(existente))).isTrue();
        assertThatThrownBy(() -> RegrasAlocacao.validarSobreposicao(nova, List.of(existente)))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("alocação fechada sobrepõe uma aberta que começou antes do seu fim")
    void deveDetectarSobreposicaoQuandoFechadaXAberta() {
        var existente = alocacao(OBRA, "2026-01-01", "2026-03-31");
        var nova = alocacao(OBRA, "2026-03-31", null);

        assertThat(RegrasAlocacao.haSobreposicao(nova, List.of(existente))).isTrue();
    }

    @Test
    @DisplayName("períodos adjacentes não se sobrepõem")
    void naoDeveDetectarSobreposicaoQuandoAdjacentes() {
        var existente = alocacao(OBRA, "2026-01-01", "2026-03-31");
        var nova = alocacao(OBRA, "2026-04-01", null);

        assertThat(RegrasAlocacao.haSobreposicao(nova, List.of(existente))).isFalse();
    }

    @Test
    @DisplayName("alocações simultâneas em obras diferentes são permitidas")
    void naoDeveDetectarSobreposicaoQuandoObrasDiferentes() {
        var existente = alocacao(OBRA, "2026-01-01", null);
        var nova = alocacao(Exemplos.id(), "2026-01-01", null);

        assertThat(RegrasAlocacao.haSobreposicao(nova, List.of(existente))).isFalse();
    }

    @Test
    @DisplayName("ignora alocações excluídas e a própria alocação numa edição")
    void naoDeveDetectarSobreposicaoQuandoExcluidaOuPropria() {
        var e = alocacao(OBRA, "2026-01-01", null);
        var excluida = new AlocacaoDTO(e.id(), e.criadoEm(), e.atualizadoEm(), true, FUNCIONARIO, OBRA,
                Funcao.PEDREIRO, e.dataInicio(), null);
        var propria = alocacao(OBRA, "2026-02-01", null);
        var editada = new AlocacaoDTO(propria.id(), null, null, false, FUNCIONARIO, OBRA, Funcao.SERVENTE,
                LocalDate.parse("2026-02-15"), null);

        assertThat(RegrasAlocacao.haSobreposicao(alocacao(OBRA, "2026-01-01", null), List.of(excluida))).isFalse();
        assertThat(RegrasAlocacao.haSobreposicao(editada, List.of(propria))).isFalse();
    }

    @Test
    @DisplayName("rejeita funcionário inativo e obra concluída")
    void deveRejeitarVinculosQuandoInativoOuConcluida() {
        assertThatThrownBy(() -> RegrasAlocacao.validarVinculos(Exemplos.funcionario(false), Exemplos.obra()))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("inativo");
        assertThatThrownBy(() -> RegrasAlocacao.validarVinculos(Exemplos.funcionario(true),
                Exemplos.obraComStatus(StatusObra.CONCLUIDA)))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("concluída");
        assertThatCode(() -> RegrasAlocacao.validarVinculos(Exemplos.funcionario(true), Exemplos.obra()))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("rejeita fim anterior ao início")
    void deveRejeitarQuandoFimAntesDoInicio() {
        assertThatThrownBy(() -> RegrasAlocacao.validar(alocacao(OBRA, "2026-05-01", "2026-04-30")))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsOnlyKeys("dataFim"));
    }

    @Test
    @DisplayName("vigência considera início, fim inclusivo e alocação em aberto")
    void deveCalcularVigenciaQuandoDataInformada() {
        var fechada = alocacao(OBRA, "2026-01-01", "2026-01-31");
        var aberta = alocacao(OBRA, "2026-02-01", null);

        assertThat(RegrasAlocacao.vigenteEm(fechada, LocalDate.parse("2026-01-31"))).isTrue();
        assertThat(RegrasAlocacao.vigenteEm(fechada, LocalDate.parse("2026-02-01"))).isFalse();
        assertThat(RegrasAlocacao.vigenteEm(aberta, LocalDate.parse("2026-01-31"))).isFalse();
        assertThat(RegrasAlocacao.vigenteEm(aberta, LocalDate.parse("2030-01-01"))).isTrue();
    }
}
