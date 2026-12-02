package br.ufg.inf.canteiro.desktop.controller;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.desktop.Contexto;
import br.ufg.inf.canteiro.desktop.model.LinhaAlocacao;
import br.ufg.inf.canteiro.desktop.util.Componentes;
import br.ufg.inf.canteiro.desktop.util.Formatadores;
import br.ufg.inf.canteiro.desktop.util.ValidacaoFormulario;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Hyperlink;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Controller do cadastro de funcionários ({@code FuncionariosView}): tabela com busca e filtro de inativos,
 * formulário lateral (CPF e telefone aceitos com ou sem máscara), inativação/reativação, exclusão e a lista
 * das obras em que o funcionário selecionado está alocado.
 */
public class FuncionariosController extends ControladorBase {

    private static final DateTimeFormatter HORA_SALVO = DateTimeFormatter.ofPattern("HH:mm");

    @FXML
    private VBox raiz;
    @FXML
    private TextField txtBusca;
    @FXML
    private CheckBox chkInativos;
    @FXML
    private Label lblContagem;
    @FXML
    private TableView<FuncionarioDTO> tabela;
    @FXML
    private TableColumn<FuncionarioDTO, String> colNome;
    @FXML
    private TableColumn<FuncionarioDTO, String> colCpf;
    @FXML
    private TableColumn<FuncionarioDTO, String> colFuncao;
    @FXML
    private TableColumn<FuncionarioDTO, String> colTelefone;
    @FXML
    private TableColumn<FuncionarioDTO, Boolean> colSituacao;
    @FXML
    private Label lblTituloForm;
    @FXML
    private StackPane caixaSituacao;
    @FXML
    private TextField txtNome;
    @FXML
    private TextField txtCpf;
    @FXML
    private ComboBox<Funcao> cbFuncao;
    @FXML
    private TextField txtTelefone;
    @FXML
    private Button btnAtivo;
    @FXML
    private Button btnExcluir;
    @FXML
    private Label lblSalvo;
    @FXML
    private VBox caixaAlocacoes;

    private final ValidacaoFormulario validacao = new ValidacaoFormulario();
    private FuncionarioDTO atual;

    /**
     * Cria o controller.
     *
     * @param ctx contexto da aplicação
     */
    public FuncionariosController(Contexto ctx) {
        super(ctx);
    }

    @Override
    protected Node raiz() {
        return raiz;
    }

    /**
     * Configura tabela, filtros e formulário e carrega a lista.
     */
    @FXML
    public void initialize() {
        Componentes.texto(colNome, FuncionarioDTO::nome);
        Componentes.texto(colCpf, f -> Formatadores.cpf(f.cpf()));
        Componentes.texto(colFuncao, f -> f.funcao().descricao());
        Componentes.texto(colTelefone, f -> Formatadores.telefone(f.telefone()));
        Componentes.grafico(colSituacao, FuncionarioDTO::ativo,
                a -> a ? Componentes.chip("Ativo", "ativo") : Componentes.chip("Inativo", "inativo"));
        tabela.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(FuncionarioDTO item, boolean vazio) {
                super.updateItem(item, vazio);
                getStyleClass().remove("linha-inativa");
                if (!vazio && item != null && !item.ativo()) {
                    getStyleClass().add("linha-inativa");
                }
            }
        });
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, antes, f) -> {
            if (f != null) {
                exibir(f);
            }
        });
        cbFuncao.setItems(FXCollections.observableArrayList(Funcao.values()));
        Componentes.exibirCom(cbFuncao, Funcao::descricao);
        txtCpf.focusedProperty().addListener((obs, antes, focado) -> {
            if (!focado) {
                String digitos = Formatadores.somenteDigitos(txtCpf.getText());
                if (digitos != null && digitos.length() == 11) {
                    txtCpf.setText(Formatadores.cpf(digitos));
                }
            }
        });
        txtTelefone.focusedProperty().addListener((obs, antes, focado) -> {
            if (!focado) {
                String digitos = Formatadores.somenteDigitos(txtTelefone.getText());
                if (digitos != null && (digitos.length() == 10 || digitos.length() == 11)) {
                    txtTelefone.setText(Formatadores.telefone(digitos));
                }
            }
        });
        validacao.campo("nome", txtNome).campo("cpf", txtCpf).campo("funcao", cbFuncao)
                .campo("telefone", txtTelefone);
        txtBusca.textProperty().addListener((obs, antes, depois) -> recarregar(null));
        chkInativos.selectedProperty().addListener((obs, antes, depois) -> recarregar(null));
        novo();
        recarregar(null);
    }

    /** Limpa o formulário para cadastrar um funcionário novo. */
    @FXML
    public void novo() {
        atual = null;
        tabela.getSelectionModel().clearSelection();
        lblTituloForm.setText("Novo funcionário");
        caixaSituacao.getChildren().clear();
        txtNome.clear();
        txtCpf.clear();
        txtTelefone.clear();
        cbFuncao.setValue(Funcao.PEDREIRO);
        btnAtivo.setVisible(false);
        btnExcluir.setVisible(false);
        lblSalvo.setText("");
        caixaAlocacoes.getChildren().setAll(textoSuave("Salve o funcionário para alocá-lo em obras."));
        validacao.limpar();
        txtNome.requestFocus();
    }

    /** Salva o funcionário do formulário (cria ou atualiza). */
    @FXML
    public void salvar() {
        FuncionarioDTO dto = new FuncionarioDTO(atual == null ? null : atual.id(),
                atual == null ? null : atual.criadoEm(), atual == null ? null : atual.atualizadoEm(), false,
                txtNome.getText(), txtCpf.getText(), cbFuncao.getValue(), txtTelefone.getText(),
                atual == null || atual.ativo());
        gravar(validacao, () -> ctx.funcionarios().salvar(dto), salvo -> {
            recarregar(salvo.id());
            lblSalvo.setText("✓ Salvo às " + LocalTime.now(ctx.relogio()).format(HORA_SALVO));
        });
    }

    /** Inativa ou reativa o funcionário selecionado. */
    @FXML
    public void alternarAtivo() {
        if (atual == null) {
            return;
        }
        String id = atual.id();
        boolean ativo = atual.ativo();
        gravar(null, () -> ativo ? ctx.funcionarios().inativar(id) : ctx.funcionarios().reativar(id), f -> {
            if (!f.ativo()) {
                chkInativos.setSelected(true);
            }
            recarregar(f.id());
        });
    }

    /** Exclui o funcionário selecionado (com confirmação); só é permitido sem alocações. */
    @FXML
    public void excluir() {
        if (atual == null) {
            return;
        }
        String id = atual.id();
        excluirComConfirmacao("Excluir funcionário", "Excluir " + atual.nome() + "?\n\nSe ele já foi alocado em "
                + "alguma obra, a exclusão é recusada: inative-o para manter o histórico.",
                () -> ctx.funcionarios().excluir(id), () -> {
                    novo();
                    recarregar(null);
                });
    }

    private void recarregar(String selecionarId) {
        String busca = txtBusca.getText();
        boolean inativos = chkInativos.isSelected();
        carregar(() -> ctx.funcionarios().listar(busca, inativos), (List<FuncionarioDTO> lista) -> {
            tabela.setItems(FXCollections.observableArrayList(lista));
            lblContagem.setText(lista.size() == 1 ? "1 funcionário" : lista.size() + " funcionários");
            if (selecionarId != null) {
                lista.stream().filter(f -> f.id().equals(selecionarId)).findFirst().ifPresentOrElse(
                        f -> tabela.getSelectionModel().select(f),
                        () -> ctx.tarefas().executar(() -> ctx.funcionarios().obter(selecionarId), this::exibir,
                                erro -> novo()));
            }
        });
    }

    private void exibir(FuncionarioDTO f) {
        atual = f;
        validacao.limpar();
        lblSalvo.setText("");
        lblTituloForm.setText("Editar funcionário");
        caixaSituacao.getChildren().setAll(f.ativo() ? Componentes.chip("Ativo", "ativo")
                : Componentes.chip("Inativo", "inativo"));
        txtNome.setText(f.nome());
        txtCpf.setText(Formatadores.cpf(f.cpf()));
        cbFuncao.setValue(f.funcao());
        txtTelefone.setText(Formatadores.telefone(f.telefone()));
        btnAtivo.setVisible(true);
        btnAtivo.setText(f.ativo() ? "Inativar" : "Reativar");
        btnExcluir.setVisible(true);
        carregar(() -> ctx.funcionarios().alocacoesDoFuncionario(f.id()), this::exibirAlocacoes);
    }

    private void exibirAlocacoes(List<LinhaAlocacao> alocacoes) {
        if (alocacoes.isEmpty()) {
            caixaAlocacoes.getChildren().setAll(textoSuave("Não está alocado em nenhuma obra."));
            return;
        }
        caixaAlocacoes.getChildren().clear();
        for (LinhaAlocacao l : alocacoes) {
            Hyperlink obra = new Hyperlink(l.nomeObra());
            obra.setOnAction(e -> ctx.navegacao().abrirObra(l.alocacao().obraId(), ObraDetalheController.ABA_EQUIPE));
            obra.setPadding(javafx.geometry.Insets.EMPTY);
            Label detalhe = new Label(l.alocacao().funcaoNaObra().descricao() + " · "
                    + Formatadores.data(l.alocacao().dataInicio()) + " a "
                    + (l.alocacao().dataFim() == null ? "em aberto" : Formatadores.data(l.alocacao().dataFim())));
            detalhe.getStyleClass().add("dica");
            VBox texto = new VBox(1, obra, detalhe);
            Region espaco = new Region();
            HBox.setHgrow(espaco, Priority.ALWAYS);
            HBox linha = new HBox(8, texto, espaco, l.vigente() ? Componentes.chip("Vigente", "vigente")
                    : Componentes.chip("Encerrada", "inativo"));
            linha.setAlignment(Pos.CENTER_LEFT);
            caixaAlocacoes.getChildren().add(linha);
        }
    }

    private static Label textoSuave(String texto) {
        Label rotulo = new Label(texto);
        rotulo.getStyleClass().add("texto-suave");
        rotulo.setWrapText(true);
        return rotulo;
    }
}
