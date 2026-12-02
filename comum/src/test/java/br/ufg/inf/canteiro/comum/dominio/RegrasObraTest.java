package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.Exemplos;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.util.List;

import static br.ufg.inf.canteiro.comum.dominio.StatusObra.CONCLUIDA;
import static br.ufg.inf.canteiro.comum.dominio.StatusObra.EM_ANDAMENTO;
import static br.ufg.inf.canteiro.comum.dominio.StatusObra.PARALISADA;
import static br.ufg.inf.canteiro.comum.dominio.StatusObra.PLANEJADA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegrasObraTest {

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"PLANEJADA,EM_ANDAMENTO", "EM_ANDAMENTO,PARALISADA", "PARALISADA,EM_ANDAMENTO",
            "EM_ANDAMENTO,CONCLUIDA", "PLANEJADA,PLANEJADA", "CONCLUIDA,CONCLUIDA"})
    @DisplayName("permite as transições previstas e manter o mesmo status")
    void devePermitirQuandoTransicaoPrevista(StatusObra de, StatusObra para) {
        assertThat(RegrasObra.transicaoPermitida(de, para)).isTrue();
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"PLANEJADA,PARALISADA", "PLANEJADA,CONCLUIDA", "PARALISADA,CONCLUIDA", "PARALISADA,PLANEJADA",
            "EM_ANDAMENTO,PLANEJADA", "CONCLUIDA,EM_ANDAMENTO", "CONCLUIDA,PLANEJADA", "CONCLUIDA,PARALISADA"})
    @DisplayName("proíbe as demais transições")
    void deveProibirQuandoTransicaoNaoPrevista(StatusObra de, StatusObra para) {
        assertThat(RegrasObra.transicaoPermitida(de, para)).isFalse();
        assertThatThrownBy(() -> RegrasObra.validarTransicao(de, para))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("não conclui a obra com etapa pendente")
    void deveRejeitarConclusaoQuandoHaEtapaPendente() {
        String obraId = Exemplos.id();
        var etapas = List.of(Exemplos.etapa(obraId, 1, 100), Exemplos.etapa(obraId, 2, 80));

        assertThat(RegrasObra.podeConcluir(etapas)).isFalse();
        assertThatThrownBy(() -> RegrasObra.validarMudancaDeStatus(EM_ANDAMENTO, CONCLUIDA, etapas))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("todas as etapas");
    }

    @Test
    @DisplayName("conclui a obra quando as etapas ativas estão concluídas, ignorando as excluídas")
    void devePermitirConclusaoQuandoEtapasAtivasConcluidas() {
        String obraId = Exemplos.id();
        var etapas = List.of(Exemplos.etapa(obraId, 1, 100),
                Exemplos.etapa(Exemplos.id(), obraId, 2, 10, true));

        assertThat(RegrasObra.podeConcluir(etapas)).isTrue();
        assertThatCode(() -> RegrasObra.validarMudancaDeStatus(EM_ANDAMENTO, CONCLUIDA, etapas))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("aceita uma obra válida")
    void deveAceitarQuandoObraValida() {
        assertThatCode(() -> RegrasObra.validar(Exemplos.obra())).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("acumula todos os erros de campo")
    void deveAcumularErrosQuandoVariosCamposInvalidos() {
        ObraDTO obra = new ObraDTO(null, null, null, false, " Ab", "", "Goiânia", "go", null,
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1), null);

        assertThatThrownBy(() -> RegrasObra.validar(obra))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsOnlyKeys("nome", "endereco", "uf", "dataPrevistaFim", "status"));
    }

    @Test
    @DisplayName("rejeita UF inexistente")
    void deveRejeitarQuandoUfInexistente() {
        ObraDTO o = Exemplos.obra();
        ObraDTO obra = new ObraDTO(o.id(), null, null, false, o.nome(), o.endereco(), o.cidade(), "XX", null,
                o.dataInicio(), o.dataPrevistaFim(), PLANEJADA);

        assertThatThrownBy(() -> RegrasObra.validar(obra))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros()).containsKey("uf"));
    }

    @Test
    @DisplayName("paralisar e retomar é permitido")
    void devePermitirQuandoParalisaERetoma() {
        assertThatCode(() -> {
            RegrasObra.validarMudancaDeStatus(EM_ANDAMENTO, PARALISADA, List.of());
            RegrasObra.validarMudancaDeStatus(PARALISADA, EM_ANDAMENTO, List.of());
        }).doesNotThrowAnyException();
    }
}
