package br.ufg.inf.canteiro.desktop;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.desktop.controller.AlocacaoDialogController;
import br.ufg.inf.canteiro.desktop.controller.ConsumoDialogController;
import br.ufg.inf.canteiro.desktop.controller.ObraDetalheController;
import br.ufg.inf.canteiro.desktop.controller.OcorrenciaDialogController;
import br.ufg.inf.canteiro.desktop.sync.PublicadorRedis;
import br.ufg.inf.canteiro.desktop.util.Navegacao;
import br.ufg.inf.canteiro.orm.Banco;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Carrega cada FXML com a fábrica de controllers real (verifica {@code fx:id}, {@code onAction} e os
 * {@code initialize()}) e abre as telas de detalhe e os diálogos com dados. Precisa de um ambiente gráfico:
 * sem tela (CI sem display) ou com {@code -Dcanteiro.testes.fx=false}, o teste é ignorado.
 */
@DisplayName("Telas FXML")
class TelasFxmlTest {

    private static boolean fxDisponivel;

    @TempDir
    Path pasta;

    private Contexto ctx;

    @BeforeAll
    static void iniciarJavaFx() {
        if ("false".equals(System.getProperty("canteiro.testes.fx"))) {
            return;
        }
        CountDownLatch pronto = new CountDownLatch(1);
        try {
            Platform.startup(pronto::countDown);
            fxDisponivel = pronto.await(10, TimeUnit.SECONDS);
        } catch (IllegalStateException jaIniciado) {
            fxDisponivel = true;
        } catch (Throwable semTela) {
            fxDisponivel = false;
        }
        if (fxDisponivel) {
            Platform.setImplicitExit(false);
        }
    }

    @BeforeEach
    void criarContexto() {
        assumeTrue(fxDisponivel, "JavaFX indisponível neste ambiente (sem tela)");
        Clock relogio = Clock.fixed(Instant.parse("2026-12-02T13:00:00Z"), ZoneId.of("America/Sao_Paulo"));
        Banco banco = new Banco("jdbc:sqlite:" + pasta.resolve("telas.sqlite"), relogio);
        ctx = new Contexto(banco, new RedisDesligado(), relogio);
    }

    @AfterEach
    void fecharContexto() {
        if (ctx != null) {
            ctx.close();
        }
    }

    @Test
    @DisplayName("carrega todas as telas e diálogos e abre os detalhes com dados")
    void deveCarregarTodasAsTelasQuandoHaDados() throws Exception {
        ObraDTO obra = ctx.obras().salvar(new ObraDTO(null, null, null, false, "Edifício Cerrado", "Rua 10, 100",
                "Goiânia", "GO", null, LocalDate.of(2026, 1, 10), LocalDate.of(2027, 6, 30),
                StatusObra.EM_ANDAMENTO));
        EtapaDTO etapa = ctx.etapas().salvar(new EtapaDTO(null, null, null, false, obra.id(), "Fundação", 1,
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 5, 31), 40, null));
        FuncionarioDTO joao = ctx.funcionarios().salvar(new FuncionarioDTO(null, null, null, false, "João",
                "529.982.247-25", Funcao.PEDREIRO, null, true));
        AlocacaoDTO alocacao = ctx.alocacoes().salvar(new AlocacaoDTO(null, null, null, false, joao.id(), obra.id(),
                Funcao.PEDREIRO, LocalDate.of(2026, 11, 1), null));
        MaterialDTO cimento = ctx.materiais().salvar(new MaterialDTO(null, null, null, false, "Cimento",
                Unidade.SACO, new BigDecimal("35.90")));
        ConsumoDTO consumo = ctx.consumos().salvar(new ConsumoDTO(null, null, null, false, cimento.id(), etapa.id(),
                LocalDate.of(2026, 12, 1), BigDecimal.TEN, null));

        naThreadFx(() -> {
            Parent principal = ctx.navegacao().carregarRaiz(Navegacao.VIEW_PRINCIPAL);
            new Scene(principal, 1280, 800).getStylesheets().add(Navegacao.CSS);
            ctx.navegacao().irParaPainel();
            ctx.navegacao().irParaFuncionarios();
            ctx.navegacao().irParaMateriais();
            ctx.navegacao().novaObra();
            ctx.navegacao().abrirObra(obra.id(), ObraDetalheController.ABA_RESUMO);
            ctx.navegacao().abrirEtapa(obra.id(), etapa.id());
            ctx.navegacao().abrirEtapa(obra.id(), null);
            AlocacaoDialogController alocar = ctx.navegacao().dialogo("AlocacaoDialog.fxml", "Alocar");
            alocar.preparar(obra, alocacao);
            ConsumoDialogController consumir = ctx.navegacao().dialogo("ConsumoDialog.fxml", "Consumo");
            consumir.preparar(etapa.id(), consumo);
            OcorrenciaDialogController ocorrer = ctx.navegacao().dialogo("OcorrenciaDialog.fxml", "Ocorrência");
            ocorrer.preparar(etapa.id(), null);
            ctx.navegacao().irParaObras();
            assertThat(ctx.navegacao().secaoProperty().get()).isEqualTo(Navegacao.Secao.OBRAS);
            return principal;
        });
        // espera as tarefas de carga em segundo plano e os callbacks na thread da interface
        CompletableFuture<Boolean> fim = new CompletableFuture<>();
        ctx.tarefas().executar(() -> true, fim::complete, fim::completeExceptionally);
        assertThat(fim.get(10, TimeUnit.SECONDS)).isTrue();
        naThreadFx(() -> null);
    }

    @Test
    @DisplayName("a navegação troca o conteúdo da área central")
    void deveTrocarConteudoQuandoNavegar() throws Exception {
        StackPane area = naThreadFx(() -> {
            StackPane a = new StackPane();
            ctx.navegacao().definirArea(a);
            ctx.navegacao().irParaMateriais();
            return a;
        });
        assertThat(area.getChildren()).hasSize(1);
        assertThat(ctx.navegacao().secaoProperty().get()).isEqualTo(Navegacao.Secao.MATERIAIS);
    }

    @Test
    @DisplayName("recarregar refaz a tela atual, exceto formulários de cadastro novo")
    void deveRecarregarTelaAtualQuandoNaoForCadastroNovo() throws Exception {
        StackPane area = new StackPane();
        boolean[] resultados = naThreadFx(() -> {
            ctx.navegacao().definirArea(area);
            boolean antes = ctx.navegacao().recarregar();
            ctx.navegacao().irParaMateriais();
            Object telaAntiga = area.getChildren().get(0);
            boolean materiais = ctx.navegacao().recarregar() && area.getChildren().get(0) != telaAntiga;
            ctx.navegacao().novaObra();
            boolean novaObra = ctx.navegacao().recarregar();
            return new boolean[]{antes, materiais, novaObra};
        });
        assertThat(resultados).containsExactly(false, true, false);
    }

    private static <T> T naThreadFx(java.util.concurrent.Callable<T> acao) throws Exception {
        AtomicReference<T> resultado = new AtomicReference<>();
        CompletableFuture<Void> feito = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                resultado.set(acao.call());
                feito.complete(null);
            } catch (Throwable e) {
                feito.completeExceptionally(e);
            }
        });
        feito.get(20, TimeUnit.SECONDS);
        return resultado.get();
    }

    /** Redis sempre fora do ar. */
    private static final class RedisDesligado implements PublicadorRedis {
        @Override
        public long publicar(String canal, String mensagem) {
            throw new IllegalStateException("offline");
        }

        @Override
        public long assinantes(String canal) {
            throw new IllegalStateException("offline");
        }

        @Override
        public boolean disponivel() {
            return false;
        }

        @Override
        public void close() {
            // nada a liberar
        }
    }
}
