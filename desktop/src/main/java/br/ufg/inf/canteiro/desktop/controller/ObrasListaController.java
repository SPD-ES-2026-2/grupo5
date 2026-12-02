package br.ufg.inf.canteiro.desktop.controller;

import br.ufg.inf.canteiro.comum.dominio.SituacaoAlvara;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.desktop.Contexto;
import br.ufg.inf.canteiro.desktop.model.LinhaObra;
import br.ufg.inf.canteiro.desktop.util.Componentes;
import br.ufg.inf.canteiro.desktop.util.Formatadores;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Controller da lista de obras ({@code ObrasListaView}): tabela com busca por nome e filtro de status; abre o
 * detalhe para editar, cria e exclui obras.
 */
public class ObrasListaController extends ControladorBase {

    @FXML
    private VBox raiz;
    @FXML
    private TextField txtBusca;
    @FXML
    private ComboBox<StatusObra> cbStatus;
    @FXML
    private Button btnAbrir;
    @FXML
    private Button btnExcluir;
    @FXML
    private TableView<LinhaObra> tabela;
    @FXML
    private TableColumn<LinhaObra, String> colNome;
    @FXML
    private TableColumn<LinhaObra, String> colCidade;
    @FXML
    private TableColumn<LinhaObra, StatusObra> colStatus;
    @FXML
    private TableColumn<LinhaObra, Integer> colPercentual;
    @FXML
    private TableColumn<LinhaObra, String> colPrevisao;
    @FXML
    private TableColumn<LinhaObra, SituacaoAlvara> colAlvara;
    @FXML
    private Label lblContagem;

    /**
     * Cria o controller.
     *
     * @param ctx contexto da aplicação
     */
    public ObrasListaController(Contexto ctx) {
        super(ctx);
    }

    @Override
    protected Node raiz() {
        return raiz;
    }

    /**
     * Configura colunas, filtros e eventos e carrega a lista.
     */
    @FXML
    public void initialize() {
        Componentes.texto(colNome, l -> l.obra().nome());
        Componentes.texto(colCidade, l -> l.obra().cidade() + "/" + l.obra().uf());
        Componentes.grafico(colStatus, l -> l.obra().status(), Componentes::chip);
        Componentes.percentual(colPercentual, LinhaObra::percentualGeral);
        Componentes.texto(colPrevisao, l -> Formatadores.data(l.obra().dataPrevistaFim()));
        Componentes.grafico(colAlvara, LinhaObra::situacaoAlvara, Componentes::chip);

        List<StatusObra> opcoes = new ArrayList<>();
        opcoes.add(null);
        opcoes.addAll(Arrays.asList(StatusObra.values()));
        cbStatus.setItems(FXCollections.observableArrayList(opcoes));
        Componentes.exibirCom(cbStatus, s -> s == null ? "Todos os status" : s.descricao());
        cbStatus.valueProperty().addListener((obs, antes, depois) -> recarregar());
        txtBusca.textProperty().addListener((obs, antes, depois) -> recarregar());

        btnAbrir.disableProperty().bind(tabela.getSelectionModel().selectedItemProperty().isNull());
        btnExcluir.disableProperty().bind(tabela.getSelectionModel().selectedItemProperty().isNull());
        tabela.setRowFactory(tv -> {
            TableRow<LinhaObra> linha = new TableRow<>();
            linha.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !linha.isEmpty()) {
                    ctx.navegacao().abrirObra(linha.getItem().obra().id(), ObraDetalheController.ABA_DADOS);
                }
            });
            return linha;
        });
        recarregar();
    }

    /** Abre o formulário de obra nova. */
    @FXML
    public void novaObra() {
        ctx.navegacao().novaObra();
    }

    /** Abre a obra selecionada. */
    @FXML
    public void abrir() {
        LinhaObra linha = tabela.getSelectionModel().getSelectedItem();
        if (linha != null) {
            ctx.navegacao().abrirObra(linha.obra().id(), ObraDetalheController.ABA_DADOS);
        }
    }

    /** Exclui a obra selecionada (com confirmação e cascata). */
    @FXML
    public void excluir() {
        LinhaObra linha = tabela.getSelectionModel().getSelectedItem();
        if (linha == null) {
            return;
        }
        excluirComConfirmacao("Excluir obra",
                "Excluir a obra \"" + linha.obra().nome() + "\"?\n\nO alvará, as etapas (com ocorrências e "
                        + "consumos) e as alocações da obra também serão excluídos.",
                () -> ctx.obras().excluir(linha.obra().id()), this::recarregar);
    }

    private void recarregar() {
        String busca = txtBusca.getText();
        StatusObra status = cbStatus.getValue();
        carregar(() -> ctx.obras().listarLinhas(busca, status), linhas -> {
            tabela.setItems(FXCollections.observableArrayList(linhas));
            lblContagem.setText(linhas.size() == 1 ? "1 obra" : linhas.size() + " obras");
        });
    }
}
