package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dominio.SituacaoAlvara;
import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dominio.TipoOcorrencia;
import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.dto.ResumoObraDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.desktop.model.CartaoObra;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ResumoService e OcorrenciaService")
class ResumoServiceTest extends CenarioDeTeste {

    private ResumoService service;
    private OcorrenciaService ocorrencias;

    @BeforeEach
    void criarService() {
        service = new ResumoService(repos, RELOGIO);
        ocorrencias = new OcorrenciaService(repos);
    }

    @Test
    @DisplayName("resume a obra com percentual, atraso das ocorrências, custo, equipe e alvará")
    void deveResumirObraQuandoHaDados() {
        ObraDTO obra = novaObra("Edifício Cerrado");
        EtapaDTO fundacao = novaEtapa(obra.id(), 1, 100);
        novaEtapa(obra.id(), 2, 20);
        ocorrencias.salvar(new OcorrenciaDTO(null, null, null, false, fundacao.id(), RELOGIO.instant().minusSeconds(3600),
                TipoOcorrencia.CHUVA, Gravidade.MEDIA, " Chuva forte parou a concretagem ", 3));
        repos.consumos().inserir(new ConsumoDTO(null, null, null, false,
                novoMaterial("Cimento", Unidade.SACO, "35.90").id(), fundacao.id(), HOJE, new BigDecimal("10"), null));
        repos.alocacoes().inserir(new AlocacaoDTO(null, null, null, false,
                novoFuncionario("João", CPF_VALIDO).id(), obra.id(), Funcao.PEDREIRO, HOJE.minusDays(1), null));

        ResumoObraDTO resumo = service.resumir(obra.id());

        assertThat(resumo.percentualGeral()).isEqualTo(60);
        assertThat(resumo.etapasPorStatus()).containsEntry(StatusEtapa.CONCLUIDA, 1)
                .containsEntry(StatusEtapa.EM_ANDAMENTO, 1);
        assertThat(resumo.diasDeImpacto()).isEqualTo(3);
        assertThat(resumo.dataPrevistaAjustada()).isEqualTo(LocalDate.of(2027, 7, 3));
        assertThat(resumo.custoMateriais()).isEqualByComparingTo("359.00");
        assertThat(resumo.funcionariosAlocadosHoje()).isEqualTo(1);
        assertThat(resumo.situacaoAlvara()).isEqualTo(SituacaoAlvara.SEM_ALVARA);
        assertThat(ocorrencias.listarPorEtapa(fundacao.id())).extracting(OcorrenciaDTO::descricao)
                .containsExactly("Chuva forte parou a concretagem");
    }

    @Test
    @DisplayName("monta um card do painel por obra, em ordem de nome")
    void deveMontarCardsQuandoHaObras() {
        novaObra("Galpão");
        novaObra("Casa");

        List<CartaoObra> painel = service.painel();

        assertThat(painel).extracting(c -> c.obra().nome()).containsExactly("Casa", "Galpão");
        assertThat(painel).allSatisfy(c -> assertThat(c.resumo().percentualGeral()).isZero());
    }

    @Test
    @DisplayName("lança EntidadeNaoEncontradaException para obra inexistente")
    void deveLancarQuandoObraNaoExiste() {
        assertThatThrownBy(() -> service.resumir("nao-existe")).isInstanceOf(EntidadeNaoEncontradaException.class);
    }

    @Test
    @DisplayName("edita e exclui ocorrência")
    void deveEditarEExcluirOcorrencia() {
        ObraDTO obra = novaObra("Edifício Cerrado");
        EtapaDTO etapa = novaEtapa(obra.id(), 1, 0);
        OcorrenciaDTO salva = ocorrencias.salvar(new OcorrenciaDTO(null, null, null, false, etapa.id(),
                RELOGIO.instant(), TipoOcorrencia.VISTORIA, Gravidade.BAIXA, "Vistoria da prefeitura", 0));

        ocorrencias.salvar(new OcorrenciaDTO(salva.id(), null, null, false, etapa.id(), salva.dataHora(),
                TipoOcorrencia.VISTORIA, Gravidade.BAIXA, "Vistoria aprovada", 1));
        assertThat(service.resumir(obra.id()).diasDeImpacto()).isEqualTo(1);

        ocorrencias.excluir(salva.id());
        assertThat(ocorrencias.listarPorEtapa(etapa.id())).isEmpty();
    }
}
