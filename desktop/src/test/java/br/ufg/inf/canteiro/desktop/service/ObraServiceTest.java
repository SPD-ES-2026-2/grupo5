package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.SituacaoAlvara;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.desktop.model.LinhaObra;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ObraService")
class ObraServiceTest extends CenarioDeTeste {

    private ObraService service;

    @BeforeEach
    void criarService() {
        service = new ObraService(repos, RELOGIO);
    }

    private static ObraDTO formulario(String id, String nome, String uf, StatusObra status) {
        return new ObraDTO(id, null, null, false, nome, " Av. Goiás, 1 ", " Goiânia ", uf, "  ",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), status);
    }

    @Test
    @DisplayName("cria obra nova como PLANEJADA quando o status vem nulo, aparando textos e a UF")
    void deveCriarObraPlanejadaENormalizadaQuandoStatusNulo() {
        ObraDTO salva = service.salvar(formulario(null, "  Residencial Aurora ", " go", null));

        assertThat(salva.id()).isNotBlank();
        assertThat(salva.status()).isEqualTo(StatusObra.PLANEJADA);
        assertThat(salva.nome()).isEqualTo("Residencial Aurora");
        assertThat(salva.cidade()).isEqualTo("Goiânia");
        assertThat(salva.uf()).isEqualTo("GO");
        assertThat(salva.responsavelTecnico()).isNull();
        assertThat(repos.outbox().contarPendentes()).isEqualTo(1);
    }

    @Test
    @DisplayName("atualiza a obra existente quando o formulário traz o id")
    void deveAtualizarQuandoFormularioTemId() {
        ObraDTO criada = service.salvar(formulario(null, "Residencial Aurora", "GO", null));

        ObraDTO alterada = service.salvar(formulario(criada.id(), "Residencial Aurora II", "GO",
                StatusObra.EM_ANDAMENTO));

        assertThat(alterada.id()).isEqualTo(criada.id());
        assertThat(service.obter(criada.id()).nome()).isEqualTo("Residencial Aurora II");
        assertThat(service.obter(criada.id()).status()).isEqualTo(StatusObra.EM_ANDAMENTO);
        assertThat(service.listar()).hasSize(1);
    }

    @Test
    @DisplayName("devolve ValidacaoException com o nome do campo do DTO quando o nome é curto")
    void deveLancarValidacaoComCampoQuandoNomeInvalido() {
        assertThatThrownBy(() -> service.salvar(formulario(null, "AB", "XX", null)))
                .isInstanceOf(ValidacaoException.class)
                .satisfies(e -> assertThat(((ValidacaoException) e).getErros()).containsKeys("nome", "uf"));
    }

    @Test
    @DisplayName("recusa transição de status não permitida (PLANEJADA → CONCLUIDA)")
    void deveRecusarQuandoTransicaoNaoPermitida() {
        ObraDTO criada = service.salvar(formulario(null, "Residencial Aurora", "GO", StatusObra.PLANEJADA));

        assertThatThrownBy(() -> service.salvar(formulario(criada.id(), "Residencial Aurora", "GO",
                StatusObra.CONCLUIDA))).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("oferece só o status atual e as transições permitidas")
    void deveOferecerSoTransicoesPermitidasQuandoListarStatus() {
        assertThat(service.statusPermitidos(null)).containsExactly(StatusObra.PLANEJADA, StatusObra.EM_ANDAMENTO);
        assertThat(service.statusPermitidos(StatusObra.PLANEJADA))
                .containsExactly(StatusObra.PLANEJADA, StatusObra.EM_ANDAMENTO);
        assertThat(service.statusPermitidos(StatusObra.EM_ANDAMENTO))
                .containsExactly(StatusObra.EM_ANDAMENTO, StatusObra.PARALISADA, StatusObra.CONCLUIDA);
        assertThat(service.statusPermitidos(StatusObra.PARALISADA))
                .containsExactly(StatusObra.EM_ANDAMENTO, StatusObra.PARALISADA);
        assertThat(service.statusPermitidos(StatusObra.CONCLUIDA)).containsExactly(StatusObra.CONCLUIDA);
    }

    @Test
    @DisplayName("lista linhas com percentual geral das etapas e situação do alvará")
    void deveCalcularPercentualEAlvaraQuandoListarLinhas() {
        ObraDTO obra = novaObra("Edifício Cerrado");
        novaEtapa(obra.id(), 1, 100);
        novaEtapa(obra.id(), 2, 50);
        repos.alvaras().salvarDaObra(new AlvaraDTO(null, null, null, false, obra.id(), "2026/001", "Prefeitura",
                LocalDate.of(2026, 1, 5), HOJE.plusDays(10)));
        novaObra("Casa Térrea");

        List<LinhaObra> linhas = service.listarLinhas(null, null);

        assertThat(linhas).extracting(l -> l.obra().nome()).containsExactly("Casa Térrea", "Edifício Cerrado");
        LinhaObra cerrado = linhas.get(1);
        assertThat(cerrado.percentualGeral()).isEqualTo(75);
        assertThat(cerrado.situacaoAlvara()).isEqualTo(SituacaoAlvara.A_VENCER);
        assertThat(linhas.get(0).situacaoAlvara()).isEqualTo(SituacaoAlvara.SEM_ALVARA);
    }

    @Test
    @DisplayName("filtra a lista por trecho do nome (sem diferenciar maiúsculas) e por status")
    void deveFiltrarQuandoInformarBuscaEStatus() {
        novaObra("Edifício Cerrado");
        novaObra("Casa Térrea");
        service.salvar(formulario(null, "Galpão Industrial", "GO", StatusObra.PLANEJADA));

        assertThat(service.listarLinhas("CERR", null)).extracting(l -> l.obra().nome())
                .containsExactly("Edifício Cerrado");
        assertThat(service.listarLinhas("", StatusObra.PLANEJADA)).extracting(l -> l.obra().nome())
                .containsExactly("Galpão Industrial");
        assertThat(service.listarLinhas("casa", StatusObra.PLANEJADA)).isEmpty();
    }

    @Test
    @DisplayName("exclui a obra em cascata (etapas deixam de aparecer)")
    void deveExcluirEmCascataQuandoExcluirObra() {
        ObraDTO obra = novaObra("Edifício Cerrado");
        novaEtapa(obra.id(), 1, 10);

        service.excluir(obra.id());

        assertThat(service.listar()).isEmpty();
        assertThat(repos.etapas().listarPorObra(obra.id())).isEmpty();
        assertThatThrownBy(() -> service.obter(obra.id())).isInstanceOf(EntidadeNaoEncontradaException.class);
    }
}
