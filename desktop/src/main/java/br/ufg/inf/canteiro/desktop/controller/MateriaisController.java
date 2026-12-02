package br.ufg.inf.canteiro.desktop.controller;

import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.desktop.Contexto;
import br.ufg.inf.canteiro.desktop.util.Alertas;
import br.ufg.inf.canteiro.desktop.util.Componentes;
import br.ufg.inf.canteiro.desktop.util.Formatadores;
import br.ufg.inf.canteiro.desktop.util.LeitorFormulario;
import br.ufg.inf.canteiro.desktop.util.ValidacaoFormulario;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Controller do cadastro de materiais ({@code MateriaisView}): tabela com busca e formulário lateral com nome,
 * unidade e custo unitário (digitado no padrão brasileiro, ex.: {@code 1.234,56}).
 */
public class MateriaisController extends ControladorBase {

    private static final DateTimeFormatter HORA_SALVO = DateTimeFormatter.ofPattern("HH:mm");

    @FXML
    private VBox raiz;
    @FXML
    private TextField txtBusca;
    @FXML
    private Label lblContagem;
    @FXML
    private TableView<MaterialDTO> tabela;
    @FXML
    private TableColumn<MaterialDTO, String> colNome;
    @FXML
    private TableColumn<MaterialDTO, String> colUnidade;
    @FXML
    private TableColumn<MaterialDTO, String> colCusto;
    @FXML
    private Label lblTituloForm;
    @FXML
    private TextField txtNome;
    @FXML
    private ComboBox<Unidade> cbUnidade;
    @FXML
    private TextField txtCusto;
    @FXML
    private Button btnExcluir;
    @FXML
    private Label lblSalvo;

    private final ValidacaoFormulario validacao = new ValidacaoFormulario();
    private MaterialDTO atual;

    /**
     * Cria o controller.
     *
     * @param ctx contexto da aplicação
     */
    public MateriaisController(Contexto ctx) {
        super(ctx);
    }

    @Override
    protected Node raiz() {
        return raiz;
    }

    /**
     * Configura tabela e formulário e carrega a lista.
     */
    @FXML
    public void initialize() {
        Componentes.texto(colNome, MaterialDTO::nome);
        Componentes.texto(colUnidade, m -> m.unidade().simbolo());
        Componentes.numero(colCusto, m -> Formatadores.moeda(m.custoUnitario()));
        cbUnidade.setItems(FXCollections.observableArrayList(Unidade.values()));
        Componentes.exibirCom(cbUnidade, u -> u.simbolo() + "  (" + u.name() + ")");
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, antes, m) -> {
            if (m != null) {
                exibir(m);
            }
        });
        txtCusto.focusedProperty().addListener((obs, antes, focado) -> {
            if (!focado) {
                try {
                    BigDecimal valor = Formatadores.lerDecimal(txtCusto.getText());
                    if (valor != null && valor.scale() <= 2) {
                        txtCusto.setText(Formatadores.decimal2(valor));
                    }
                } catch (IllegalArgumentException e) {
                    // mantém o texto; o erro aparece ao salvar
                }
            }
        });
        validacao.campo("nome", txtNome).campo("unidade", cbUnidade).campo("custoUnitario", txtCusto);
        txtBusca.textProperty().addListener((obs, antes, depois) -> recarregar(null));
        novo();
        recarregar(null);
    }

    /** Limpa o formulário para cadastrar um material novo. */
    @FXML
    public void novo() {
        atual = null;
        tabela.getSelectionModel().clearSelection();
        lblTituloForm.setText("Novo material");
        txtNome.clear();
        cbUnidade.setValue(Unidade.UN);
        txtCusto.clear();
        btnExcluir.setVisible(false);
        lblSalvo.setText("");
        validacao.limpar();
        txtNome.requestFocus();
    }

    /** Salva o material do formulário (cria ou atualiza). */
    @FXML
    public void salvar() {
        MaterialDTO dto;
        try {
            LeitorFormulario leitor = new LeitorFormulario();
            BigDecimal custo = leitor.decimal("custoUnitario", txtCusto);
            leitor.lancarSeHouverErros();
            dto = new MaterialDTO(atual == null ? null : atual.id(), atual == null ? null : atual.criadoEm(),
                    atual == null ? null : atual.atualizadoEm(), false, txtNome.getText(), cbUnidade.getValue(),
                    custo);
        } catch (ValidacaoException e) {
            Alertas.tratar(janela(), e, validacao);
            return;
        }
        gravar(validacao, () -> ctx.materiais().salvar(dto), salvo -> {
            recarregar(salvo.id());
            lblSalvo.setText("✓ Salvo às " + LocalTime.now(ctx.relogio()).format(HORA_SALVO));
        });
    }

    /** Exclui o material selecionado (com confirmação); só é permitido sem consumos. */
    @FXML
    public void excluir() {
        if (atual == null) {
            return;
        }
        String id = atual.id();
        excluirComConfirmacao("Excluir material", "Excluir o material \"" + atual.nome() + "\"?\n\n"
                        + "Se ele já tiver consumos lançados, a exclusão é recusada.",
                () -> ctx.materiais().excluir(id), () -> {
                    novo();
                    recarregar(null);
                });
    }

    private void recarregar(String selecionarId) {
        String busca = txtBusca.getText();
        carregar(() -> ctx.materiais().listar(busca), (List<MaterialDTO> lista) -> {
            tabela.setItems(FXCollections.observableArrayList(lista));
            lblContagem.setText(lista.size() == 1 ? "1 material" : lista.size() + " materiais");
            if (selecionarId != null) {
                lista.stream().filter(m -> m.id().equals(selecionarId)).findFirst()
                        .ifPresent(m -> tabela.getSelectionModel().select(m));
            }
        });
    }

    private void exibir(MaterialDTO m) {
        atual = m;
        validacao.limpar();
        lblSalvo.setText("");
        lblTituloForm.setText("Editar material");
        txtNome.setText(m.nome());
        cbUnidade.setValue(m.unidade());
        txtCusto.setText(Formatadores.decimal2(m.custoUnitario()));
        btnExcluir.setVisible(true);
    }
}
