package br.ufg.inf.canteiro.desktop.controller;

import br.ufg.inf.canteiro.desktop.Contexto;
import br.ufg.inf.canteiro.desktop.sync.StatusSincronizacao;
import br.ufg.inf.canteiro.desktop.util.Formatadores;
import br.ufg.inf.canteiro.desktop.util.Navegacao.Secao;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.ZoneId;

/**
 * Controller da janela principal ({@code MainView}): menu lateral, área central onde as telas são trocadas,
 * barra de status da sincronização ("Redis online · Integrador offline · 3 eventos pendentes") e aviso de
 * alterações recebidas do escritório ("2 alterações recebidas do escritório · Atualizar tela"). Ambos são
 * atualizados a cada {@value #INTERVALO_STATUS_SEGUNDOS} segundos sem bloquear a interface.
 */
public class MainController extends ControladorBase {

    /** Intervalo de atualização da barra de status, em segundos. */
    public static final int INTERVALO_STATUS_SEGUNDOS = 3;

    private static final Logger LOG = LoggerFactory.getLogger(MainController.class);

    @FXML
    private BorderPane raiz;
    @FXML
    private StackPane area;
    @FXML
    private ToggleGroup grupoMenu;
    @FXML
    private ToggleButton menuPainel;
    @FXML
    private ToggleButton menuObras;
    @FXML
    private ToggleButton menuFuncionarios;
    @FXML
    private ToggleButton menuMateriais;
    @FXML
    private Label lblBanco;
    @FXML
    private Region indicadorRedis;
    @FXML
    private Label lblRedis;
    @FXML
    private Region indicadorIntegrador;
    @FXML
    private Label lblIntegrador;
    @FXML
    private HBox avisoRecebidos;
    @FXML
    private Label lblRecebidos;
    @FXML
    private Label lblPendentes;
    @FXML
    private Label lblUltimaRodada;

    private Timeline atualizacaoStatus;
    private boolean consultandoStatus;
    private boolean consultandoRecebidos;

    /**
     * Cria o controller.
     *
     * @param ctx contexto da aplicação
     */
    public MainController(Contexto ctx) {
        super(ctx);
    }

    @Override
    protected Node raiz() {
        return raiz;
    }

    /**
     * Liga a navegação à área central, abre a lista de obras e agenda a atualização da barra de status.
     */
    @FXML
    public void initialize() {
        ctx.navegacao().definirArea(area);
        ctx.navegacao().secaoProperty().addListener((obs, antes, secao) -> destacar(secao));
        // um botão do menu nunca fica "desmarcado" ao ser clicado de novo
        grupoMenu.selectedToggleProperty().addListener((obs, antes, depois) -> {
            if (depois == null && antes != null) {
                antes.setSelected(true);
            }
        });
        String url = ctx.urlBanco();
        lblBanco.setText("Banco local: " + url.replaceFirst("^jdbc:sqlite:", ""));
        lblBanco.setTooltip(new Tooltip(url));

        atualizacaoStatus = new Timeline(new KeyFrame(Duration.seconds(INTERVALO_STATUS_SEGUNDOS),
                e -> atualizarStatus()));
        atualizacaoStatus.setCycleCount(Timeline.INDEFINITE);
        atualizacaoStatus.play();
        atualizarStatus();

        ctx.navegacao().irParaObras();
    }

    /**
     * Recarrega a tela exibida com os dados recebidos do escritório e esconde o aviso.
     */
    @FXML
    public void atualizarTela() {
        ctx.recebimentos().marcarVistos();
        mostrarAviso(0);
        ctx.navegacao().recarregar();
    }

    /**
     * Esconde o aviso de alterações recebidas sem recarregar a tela.
     */
    @FXML
    public void dispensarAviso() {
        ctx.recebimentos().marcarVistos();
        mostrarAviso(0);
    }

    /** Exibe o painel. */
    @FXML
    public void irParaPainel() {
        ctx.navegacao().irParaPainel();
    }

    /** Exibe a lista de obras. */
    @FXML
    public void irParaObras() {
        ctx.navegacao().irParaObras();
    }

    /** Exibe o cadastro de funcionários. */
    @FXML
    public void irParaFuncionarios() {
        ctx.navegacao().irParaFuncionarios();
    }

    /** Exibe o cadastro de materiais. */
    @FXML
    public void irParaMateriais() {
        ctx.navegacao().irParaMateriais();
    }

    private void destacar(Secao secao) {
        ToggleButton botao = switch (secao) {
            case PAINEL -> menuPainel;
            case OBRAS -> menuObras;
            case FUNCIONARIOS -> menuFuncionarios;
            case MATERIAIS -> menuMateriais;
        };
        botao.setSelected(true);
    }

    private void atualizarStatus() {
        atualizarRecebidos();
        if (consultandoStatus) {
            return;
        }
        consultandoStatus = true;
        ctx.tarefas().executar(() -> ctx.publicador().status(), status -> {
            consultandoStatus = false;
            exibir(status);
        }, erro -> {
            consultandoStatus = false;
            LOG.warn("Não foi possível consultar o outbox: {}", erro.getMessage());
            lblPendentes.setText("Outbox indisponível");
        });
    }

    private void atualizarRecebidos() {
        if (consultandoRecebidos) {
            return;
        }
        consultandoRecebidos = true;
        ctx.tarefas().executar(() -> ctx.recebimentos().contarNovos(), novos -> {
            consultandoRecebidos = false;
            mostrarAviso(novos);
        }, erro -> {
            consultandoRecebidos = false;
            LOG.warn("Não foi possível consultar as alterações recebidas: {}", erro.getMessage());
        });
    }

    private void mostrarAviso(long novos) {
        boolean visivel = novos > 0;
        avisoRecebidos.setVisible(visivel);
        avisoRecebidos.setManaged(visivel);
        lblRecebidos.setText(Formatadores.recebidas(novos));
    }

    private void exibir(StatusSincronizacao status) {
        lblPendentes.setText(Formatadores.pendentes(status.pendentes()));
        indicadorRedis.getStyleClass().removeAll("online", "offline");
        indicadorIntegrador.getStyleClass().removeAll("online", "offline");
        if (status.ultimaRodada() == null) {
            lblRedis.setText("Verificando Redis…");
            lblIntegrador.setText("Verificando integrador…");
            lblUltimaRodada.setText("");
            return;
        }
        indicadorRedis.getStyleClass().add(status.redisOnline() ? "online" : "offline");
        lblRedis.setText(status.redisOnline() ? "Redis online" : "Redis offline");
        indicadorIntegrador.getStyleClass().add(status.integradorOnline() ? "online" : "offline");
        lblIntegrador.setText(status.integradorOnline() ? "Integrador online" : "Integrador offline");
        lblUltimaRodada.setText("Última sincronização: "
                + Formatadores.hora(status.ultimaRodada(), ZoneId.systemDefault())
                + (status.publicadosNaUltimaRodada() > 0
                ? " · " + status.publicadosNaUltimaRodada() + " publicado(s)" : ""));
    }
}
