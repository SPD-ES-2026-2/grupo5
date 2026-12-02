package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.Exemplos;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.dto.ResumoObraDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CalculadoraResumoObraTest {

    private static final LocalDate HOJE = Exemplos.HOJE;

    @Test
    @DisplayName("obra sem etapas tem resumo zerado e sem alvará")
    void deveZerarQuandoObraSemEtapas() {
        ObraDTO obra = Exemplos.obra();

        ResumoObraDTO resumo = CalculadoraResumoObra.calcular(obra, null, List.of(), List.of(), List.of(), List.of(), HOJE);

        assertThat(resumo.percentualGeral()).isZero();
        assertThat(resumo.etapasPorStatus()).containsOnlyKeys(StatusEtapa.values()).allSatisfy((s, n) -> assertThat(n).isZero());
        assertThat(resumo.diasDeImpacto()).isZero();
        assertThat(resumo.dataPrevistaAjustada()).isEqualTo(obra.dataPrevistaFim());
        assertThat(resumo.custoMateriais()).isEqualByComparingTo("0.00");
        assertThat(resumo.funcionariosAlocadosHoje()).isZero();
        assertThat(resumo.situacaoAlvara()).isEqualTo(SituacaoAlvara.SEM_ALVARA);
    }

    @Test
    @DisplayName("calcula média, contagens, impacto, custo, equipe e alvará")
    void deveCalcularQuandoObraComEtapas() {
        ObraDTO obra = Exemplos.obra();
        EtapaDTO fundacao = Exemplos.etapa(obra.id(), 1, 100);
        EtapaDTO estrutura = Exemplos.etapa(obra.id(), 2, 45);
        EtapaDTO alvenaria = Exemplos.etapa(obra.id(), 3, 0);
        String materialId = Exemplos.id();
        String funcionarioA = Exemplos.id();
        String funcionarioB = Exemplos.id();

        ResumoObraDTO resumo = CalculadoraResumoObra.calcular(obra,
                Exemplos.alvara(obra.id(), HOJE.plusDays(10)),
                List.of(fundacao, estrutura, alvenaria),
                List.of(Exemplos.ocorrencia(fundacao.id(), 2), Exemplos.ocorrencia(estrutura.id(), 3)),
                List.of(Exemplos.consumo(materialId, fundacao.id(), "10", "35.90"),
                        Exemplos.consumo(materialId, estrutura.id(), "2.5", "10.10")),
                List.of(Exemplos.alocacao(funcionarioA, obra.id(), HOJE.minusDays(30), null),
                        Exemplos.alocacao(funcionarioA, obra.id(), HOJE.minusDays(90), HOJE.minusDays(60)),
                        Exemplos.alocacao(funcionarioB, obra.id(), HOJE.plusDays(1), null)),
                HOJE);

        assertThat(resumo.percentualGeral()).isEqualTo(48); // (100 + 45 + 0) / 3 = 48,33
        assertThat(resumo.etapasPorStatus())
                .containsEntry(StatusEtapa.CONCLUIDA, 1)
                .containsEntry(StatusEtapa.EM_ANDAMENTO, 1)
                .containsEntry(StatusEtapa.NAO_INICIADA, 1);
        assertThat(resumo.diasDeImpacto()).isEqualTo(5);
        assertThat(resumo.dataPrevistaAjustada()).isEqualTo(obra.dataPrevistaFim().plusDays(5));
        assertThat(resumo.custoMateriais()).isEqualTo(new BigDecimal("384.25")); // 359,00 + 25,25
        assertThat(resumo.funcionariosAlocadosHoje()).isEqualTo(1);
        assertThat(resumo.situacaoAlvara()).isEqualTo(SituacaoAlvara.A_VENCER);
    }

    @Test
    @DisplayName("ignora etapas excluídas e as ocorrências e consumos delas")
    void deveIgnorarQuandoRegistrosExcluidos() {
        ObraDTO obra = Exemplos.obra();
        EtapaDTO ativa = Exemplos.etapa(obra.id(), 1, 50);
        EtapaDTO excluida = Exemplos.etapa(Exemplos.id(), obra.id(), 2, 100, true);
        OcorrenciaDTO o = Exemplos.ocorrencia(ativa.id(), 7);
        OcorrenciaDTO ocorrenciaExcluida = new OcorrenciaDTO(o.id(), o.criadoEm(), o.atualizadoEm(), true,
                o.etapaId(), o.dataHora(), o.tipo(), o.gravidade(), o.descricao(), 7);
        ConsumoDTO consumoDaExcluida = Exemplos.consumo(Exemplos.id(), excluida.id(), "100", "100.00");

        ResumoObraDTO resumo = CalculadoraResumoObra.calcular(obra, null, List.of(ativa, excluida),
                List.of(ocorrenciaExcluida, Exemplos.ocorrencia(excluida.id(), 4)),
                List.of(consumoDaExcluida), List.of(), HOJE);

        assertThat(resumo.percentualGeral()).isEqualTo(50);
        assertThat(resumo.etapasPorStatus()).containsEntry(StatusEtapa.CONCLUIDA, 0);
        assertThat(resumo.diasDeImpacto()).isZero();
        assertThat(resumo.custoMateriais()).isEqualByComparingTo("0");
    }
}
