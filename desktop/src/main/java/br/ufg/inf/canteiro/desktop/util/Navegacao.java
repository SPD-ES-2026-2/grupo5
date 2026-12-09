package br.ufg.inf.canteiro.desktop.util;

import br.ufg.inf.canteiro.desktop.controller.ControladorDialogo;
import br.ufg.inf.canteiro.desktop.controller.EtapaDetalheController;
import br.ufg.inf.canteiro.desktop.controller.ObraDetalheController;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Window;
import javafx.util.Callback;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.Objects;

/**
 * Navegação entre telas: carrega os FXML com a fábrica de controllers do contexto, troca o conteúdo da área
 * central da {@code MainView} e abre os diálogos. Também informa qual seção do menu lateral está ativa.
 */
public class Navegacao {

    /** Pasta dos FXML no classpath. */
    public static final String PASTA = "/br/ufg/inf/canteiro/desktop/view/";
    /** Folha de estilos da aplicação (URL externa). */
    public static final String CSS = Objects.requireNonNull(Navegacao.class.getResource(PASTA + "css/canteiro.css"),
            "canteiro.css").toExternalForm();
    /** FXML da janela principal. */
    public static final String VIEW_PRINCIPAL = "MainView.fxml";

    /** Seções do menu lateral. */
    public enum Secao {
        /** Lista e detalhes de obras e etapas. */
        OBRAS,
        /** Cadastro de funcionários. */
        FUNCIONARIOS,
        /** Cadastro de materiais. */
        MATERIAIS,
        /** Painel de resumo das obras. */
        PAINEL
    }

    private final Callback<Class<?>, Object> fabrica;
    private final ObjectProperty<Secao> secao = new SimpleObjectProperty<>();
    private StackPane area;
    private Runnable telaAtual;

    /**
     * Cria a navegação.
     *
     * @param fabrica fábrica de controllers (normalmente {@code Contexto::criarController})
     */
    public Navegacao(Callback<Class<?>, Object> fabrica) {
        this.fabrica = Objects.requireNonNull(fabrica, "fabrica");
    }

    /**
     * Define a área central onde as telas são exibidas (chamado pela {@code MainView}).
     *
     * @param area área central
     */
    public void definirArea(StackPane area) {
        this.area = area;
    }

    /**
     * Seção do menu lateral correspondente à tela exibida.
     *
     * @return propriedade observável da seção
     */
    public ObjectProperty<Secao> secaoProperty() {
        return secao;
    }

    /**
     * Janela principal (dona dos diálogos), se já estiver exibida.
     *
     * @return janela, ou {@code null}
     */
    public Window janela() {
        return area == null || area.getScene() == null ? null : area.getScene().getWindow();
    }

    /**
     * Carrega um FXML e devolve o nó raiz.
     *
     * @param fxml nome do arquivo na pasta de views
     * @return nó raiz
     */
    public Parent carregarRaiz(String fxml) {
        return carregar(fxml).getRoot();
    }

    /**
     * Carrega um FXML com a fábrica de controllers.
     *
     * @param fxml nome do arquivo na pasta de views
     * @return o loader já carregado (raiz e controller disponíveis)
     * @throws UncheckedIOException se o FXML não puder ser lido
     */
    public FXMLLoader carregar(String fxml) {
        URL local = Objects.requireNonNull(Navegacao.class.getResource(PASTA + fxml), "FXML não encontrado: " + fxml);
        FXMLLoader loader = new FXMLLoader(local);
        loader.setControllerFactory(fabrica);
        try {
            loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao carregar " + fxml, e);
        }
        return loader;
    }

    /**
     * Exibe uma tela na área central.
     *
     * @param fxml  nome do arquivo na pasta de views
     * @param secao seção do menu que fica destacada
     * @param <C>   tipo do controller
     * @return o controller da tela exibida
     */
    public <C> C exibir(String fxml, Secao secao) {
        FXMLLoader loader = carregar(fxml);
        if (area != null) {
            area.getChildren().setAll((Parent) loader.getRoot());
        }
        this.secao.set(secao);
        return loader.getController();
    }

    /**
     * Abre um diálogo cujo FXML tem um {@link DialogPane} como raiz.
     *
     * @param fxml   nome do arquivo na pasta de views
     * @param titulo título da janela do diálogo
     * @param <C>    tipo do controller
     * @return o controller, já ligado ao diálogo (exibir com {@code exibirEAguardar()})
     */
    public <C extends ControladorDialogo<?>> C dialogo(String fxml, String titulo) {
        FXMLLoader loader = carregar(fxml);
        DialogPane painel = loader.getRoot();
        painel.getStylesheets().add(CSS);
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle(titulo);
        dialogo.setHeaderText(titulo);
        dialogo.setDialogPane(painel);
        Window dono = janela();
        if (dono != null) {
            dialogo.initOwner(dono);
        }
        C controller = loader.getController();
        controller.configurar(dialogo);
        return controller;
    }

    /**
     * Recarrega a tela exibida, relendo os dados do banco (usado depois de chegarem alterações do escritório).
     * Formulários de cadastro novo não são recarregados, para não perder o que já foi digitado.
     *
     * @return {@code true} se havia uma tela recarregável
     */
    public boolean recarregar() {
        if (telaAtual == null) {
            return false;
        }
        telaAtual.run();
        return true;
    }

    // ------------------------------------------------------------------ atalhos

    /** Exibe a lista de obras. */
    public void irParaObras() {
        telaAtual = this::irParaObras;
        exibir("ObrasListaView.fxml", Secao.OBRAS);
    }

    /** Exibe o cadastro de funcionários. */
    public void irParaFuncionarios() {
        telaAtual = this::irParaFuncionarios;
        exibir("FuncionariosView.fxml", Secao.FUNCIONARIOS);
    }

    /** Exibe o cadastro de materiais. */
    public void irParaMateriais() {
        telaAtual = this::irParaMateriais;
        exibir("MateriaisView.fxml", Secao.MATERIAIS);
    }

    /** Exibe o painel de resumo. */
    public void irParaPainel() {
        telaAtual = this::irParaPainel;
        exibir("PainelView.fxml", Secao.PAINEL);
    }

    /** Abre o formulário de uma obra nova. */
    public void novaObra() {
        telaAtual = null;
        ObraDetalheController c = exibir("ObraDetalheView.fxml", Secao.OBRAS);
        c.novaObra();
    }

    /**
     * Abre os detalhes de uma obra.
     *
     * @param obraId id da obra
     * @param aba    aba inicial ({@link ObraDetalheController#ABA_DADOS}, {@code ABA_ETAPAS}...)
     */
    public void abrirObra(String obraId, String aba) {
        telaAtual = () -> abrirObra(obraId, aba);
        ObraDetalheController c = exibir("ObraDetalheView.fxml", Secao.OBRAS);
        c.abrir(obraId, aba);
    }

    /**
     * Abre os detalhes de uma etapa, ou o formulário de uma etapa nova.
     *
     * @param obraId  id da obra
     * @param etapaId id da etapa ({@code null} para nova)
     */
    public void abrirEtapa(String obraId, String etapaId) {
        telaAtual = etapaId == null ? null : () -> abrirEtapa(obraId, etapaId);
        EtapaDetalheController c = exibir("EtapaDetalheView.fxml", Secao.OBRAS);
        c.abrir(obraId, etapaId);
    }
}
