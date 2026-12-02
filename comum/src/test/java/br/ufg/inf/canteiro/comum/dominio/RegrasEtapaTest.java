package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.Exemplos;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegrasEtapaTest {

    @ParameterizedTest(name = "{0}% → {1}")
    @CsvSource({"0,NAO_INICIADA", "1,EM_ANDAMENTO", "50,EM_ANDAMENTO", "99,EM_ANDAMENTO", "100,CONCLUIDA"})
    @DisplayName("deriva o status do percentual")
    void deveDerivarStatusQuandoPercentualInformado(int percentual, StatusEtapa esperado) {
        assertThat(RegrasEtapa.statusPara(percentual)).isEqualTo(esperado);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 101})
    @DisplayName("rejeita percentual fora de 0–100 ao derivar status")
    void deveRejeitarQuandoPercentualForaDoIntervalo(int percentual) {
        assertThatThrownBy(() -> RegrasEtapa.statusPara(percentual)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("aceita etapa dentro do período da obra")
    void deveAceitarQuandoDatasDentroDaObra() {
        ObraDTO obra = Exemplos.obra();
        assertThatCode(() -> RegrasEtapa.validar(Exemplos.etapa(obra.id(), 1, 0), obra)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("rejeita início antes da obra e fim depois do fim previsto da obra")
    void deveRejeitarQuandoDatasForaDaObra() {
        ObraDTO obra = Exemplos.obra();
        EtapaDTO etapa = etapaComDatas(obra.id(), LocalDate.of(2025, 12, 1), LocalDate.of(2027, 7, 1));

        assertThatThrownBy(() -> RegrasEtapa.validar(etapa, obra))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsOnlyKeys("dataInicioPrevista", "dataFimPrevista"));
    }

    @Test
    @DisplayName("rejeita fim anterior ao início")
    void deveRejeitarQuandoFimAntesDoInicio() {
        ObraDTO obra = Exemplos.obra();
        EtapaDTO etapa = etapaComDatas(obra.id(), LocalDate.of(2026, 3, 1), LocalDate.of(2026, 2, 1));

        assertThatThrownBy(() -> RegrasEtapa.validar(etapa, obra))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsOnlyKeys("dataFimPrevista"));
    }

    @Test
    @DisplayName("rejeita ordem menor que 1 e percentual acima de 100")
    void deveRejeitarQuandoOrdemEPercentualInvalidos() {
        ObraDTO obra = Exemplos.obra();
        EtapaDTO e = Exemplos.etapa(obra.id(), 1, 0);
        EtapaDTO etapa = new EtapaDTO(e.id(), null, null, false, obra.id(), "Fundação", 0,
                e.dataInicioPrevista(), e.dataFimPrevista(), 120, StatusEtapa.CONCLUIDA);

        assertThatThrownBy(() -> RegrasEtapa.validar(etapa, obra))
                .isInstanceOfSatisfying(ValidacaoException.class, ex -> assertThat(ex.getErros())
                        .containsOnlyKeys("ordem", "percentualConcluido"));
    }

    @Test
    @DisplayName("ordem já usada por outra etapa ativa é recusada; excluída ou a própria etapa não contam")
    void deveVerificarOrdemQuandoOutrasEtapasExistem() {
        String obraId = Exemplos.id();
        EtapaDTO ativa = Exemplos.etapa(obraId, 1, 0);
        EtapaDTO excluida = Exemplos.etapa(Exemplos.id(), obraId, 2, 0, true);
        var etapas = List.of(ativa, excluida);

        assertThat(RegrasEtapa.ordemDisponivel(1, null, etapas)).isFalse();
        assertThat(RegrasEtapa.ordemDisponivel(1, ativa.id(), etapas)).isTrue();
        assertThat(RegrasEtapa.ordemDisponivel(2, null, etapas)).isTrue();
        assertThatThrownBy(() -> RegrasEtapa.validarOrdem(Exemplos.etapa(obraId, 1, 0), etapas))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    private static EtapaDTO etapaComDatas(String obraId, LocalDate inicio, LocalDate fim) {
        return new EtapaDTO(Exemplos.id(), null, null, false, obraId, "Fundação", 1, inicio, fim, 0,
                StatusEtapa.NAO_INICIADA);
    }
}
