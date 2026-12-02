package br.ufg.inf.canteiro.desktop.controller;

import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dominio.Uf;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.ResumoObraDTO;
import br.ufg.inf.canteiro.desktop.Contexto;
import br.ufg.inf.canteiro.desktop.model.LinhaAlocacao;
import br.ufg.inf.canteiro.desktop.util.Componentes;
import br.ufg.inf.canteiro.desktop.util.Formatadores;
import br.ufg.inf.canteiro.desktop.util.LeitorFormulario;
import br.ufg.inf.canteiro.desktop.util.ValidacaoFormulario;
import br.ufg.inf.canteiro.desktop.util.VisaoResumo;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.desktop.util.Alertas;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;

/**
 * Controller do detalhe da obra ({@code ObraDetalheView}). Abas: <b>Dados</b> (formulário da obra, com o status
 * limitado às transições permitidas), <b>Alvará</b> (1:1), <b>Etapas</b> (1:N), <b>Equipe</b> (alocações N:M,
 * via {@code AlocacaoDialog}) e <b>Resumo</b> ({@code ResumoObraDTO}). Para uma obra nova só a aba Dados fica
 * habilitada até o primeiro salvamento.
 */
public class ObraDetalheController extends ControladorBase {

    /** Identificador da aba Dados. */
    public static final String ABA_DADOS = "dados";
    /** Identificador da aba Alvará. */
    public static final String ABA_ALVARA = "alvara";
    /** Identificador da aba Etapas. */
    public static final String ABA_ETAPAS = "etapas";
    /** Identificador da aba Equipe. */
    public static final String ABA_EQUIPE = "equipe";
    /** Identificador da aba Resumo. */
    public static final String ABA_RESUMO = "resumo";

    private static final DateTimeFormatter HORA_SALVO = DateTimeFormatter.ofPattern("HH:mm");

    @FXML
    private VBox raiz;
    @FXML
    private Label lblTitulo;
    @FXML
    private Label lblSubtitulo;
    @FXML
    private StackPane caixaStatus;
    @FXML
    private TabPane abas;
    @FXML
    private Tab abaDados;
    @FXML
    private Tab abaAlvara;
    @FXML
    private Tab abaEtapas;
    @FXML
    private Tab abaEquipe;
    @FXML
    private Tab abaResumo;

    // Dados
    @FXML
    private TextField txtNome;
    @FXML
    private TextField txtEndereco;
    @FXML
    private TextField txtCidade;
    @FXML
    private ComboBox<String> cbUf;
    @FXML
    private TextField txtResponsavel;
    @FXML
    private DatePicker dpInicio;
    @FXML
    private DatePicker dpFim;
    @FXML
    private ComboBox<StatusObra> cbStatus;
    @FXML
    private Label lblDicaStatus;
    @FXML
    private Label lblSalvoDados;
    @FXML
    private Button btnExcluirObra;

    // Alvará
    @FXML
    private StackPane caixaSituacaoAlvara;
    @FXML
    private TextField txtNumeroAlvara;
    @FXML
    private TextField txtOrgaoAlvara;
    @FXML
    private DatePicker dpEmissaoAlvara;
    @FXML
    private DatePicker dpValidadeAlvara;
    @FXML
    private Label lblSalvoAlvara;
    @FXML
    private Button btnExcluirAlvara;

    // Etapas
    @FXML
    private Button btnAbrirEtapa;
    @FXML
    private Button btnExcluirEtapa;
    @FXML
    private TableView<EtapaDTO> tabelaEtapas;
    @FXML
    private TableColumn<EtapaDTO, String> colEtapaOrdem;
    @FXML
    private TableColumn<EtapaDTO, String> colEtapaNome;
    @FXML
    private TableColumn<EtapaDTO, String> colEtapaInicio;
    @FXML
    private TableColumn<EtapaDTO, String> colEtapaFim;
    @FXML
    private TableColumn<EtapaDTO, Integer> colEtapaPercentual;
    @FXML
    private TableColumn<EtapaDTO, StatusEtapa> colEtapaStatus;

    // Equipe
    @FXML
    private Button btnAlocar;
    @FXML
    private Button btnEditarAlocacao;
    @FXML
    private Button btnExcluirAlocacao;
    @FXML
    private TableView<LinhaAlocacao> tabelaEquipe;
    @FXML
    private TableColumn<LinhaAlocacao, String> colEquipeNome;
    @FXML
    private TableColumn<LinhaAlocacao, String> colEquipeFuncao;
    @FXML
    private TableColumn<LinhaAlocacao, String> colEquipeInicio;
    @FXML
    private TableColumn<LinhaAlocacao, String> colEquipeFim;
    @FXML
    private TableColumn<LinhaAlocacao, Boolean> colEquipeSituacao;

    // Resumo
    @FXML
    private VBox caixaResumo;

    private final ValidacaoFormulario validacaoDados = new ValidacaoFormulario();
    private final ValidacaoFormulario validacaoAlvara = new ValidacaoFormulario();
    private ObraDTO obra;
    private AlvaraDTO alvara;

    /**
     * Cria o controller.
     *
     * @param ctx contexto da aplicação
     */
    public ObraDetalheController(Contexto ctx) {
        super(ctx);
    }

    @Override
    protected Node raiz() {
        return raiz;
    }

    /**
     * Configura campos, tabelas e o destaque de validação.
     */
    @FXML
    public void initialize() {
        cbUf.setItems(FXCollections.observableArrayList(Arrays.stream(Uf.values()).map(Enum::name).toList()));
        Componentes.exibirCom(cbStatus, StatusObra::descricao);
        Componentes.configurarDatas(dpInicio, dpFim, dpEmissaoAlvara, dpValidadeAlvara);
        cbStatus.valueProperty().addListener((obs, antes, depois) -> atualizarDicaStatus());

        validacaoDados.campo("nome", txtNome).campo("endereco", txtEndereco).campo("cidade", txtCidade)
                .campo("uf", cbUf).campo("responsavelTecnico", txtResponsavel).campo("dataInicio", dpInicio)
                .campo("dataPrevistaFim", dpFim).campo("status", cbStatus);
        validacaoAlvara.campo("numero", txtNumeroAlvara).campo("orgaoEmissor", txtOrgaoAlvara)
                .campo("dataEmissao", dpEmissaoAlvara).campo("dataValidade", dpValidadeAlvara);

        Componentes.texto(colEtapaOrdem, e -> String.valueOf(e.ordem()));
        Componentes.texto(colEtapaNome, EtapaDTO::nome);
        Componentes.texto(colEtapaInicio, e -> Formatadores.data(e.dataInicioPrevista()));
        Componentes.texto(colEtapaFim, e -> Formatadores.data(e.dataFimPrevista()));
        Componentes.percentual(colEtapaPercentual, EtapaDTO::percentualConcluido);
        Componentes.grafico(colEtapaStatus, EtapaDTO::status, Componentes::chip);
        btnAbrirEtapa.disableProperty().bind(tabelaEtapas.getSelectionModel().selectedItemProperty().isNull());
        btnExcluirEtapa.disableProperty().bind(tabelaEtapas.getSelectionModel().selectedItemProperty().isNull());
        tabelaEtapas.setRowFactory(tv -> {
            TableRow<EtapaDTO> linha = new TableRow<>();
            linha.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !linha.isEmpty()) {
                    ctx.navegacao().abrirEtapa(obra.id(), linha.getItem().id());
                }
            });
            return linha;
        });

        Componentes.texto(colEquipeNome, LinhaAlocacao::nomeFuncionario);
        Componentes.texto(colEquipeFuncao, l -> l.alocacao().funcaoNaObra().descricao());
        Componentes.texto(colEquipeInicio, l -> Formatadores.data(l.alocacao().dataInicio()));
        Componentes.texto(colEquipeFim, l -> l.alocacao().dataFim() == null ? "em aberto"
                : Formatadores.data(l.alocacao().dataFim()));
        Componentes.grafico(colEquipeSituacao, LinhaAlocacao::vigente,
                v -> v ? Componentes.chip("Vigente", "vigente") : Componentes.chip("Fora do período", "inativo"));
        btnEditarAlocacao.disableProperty().bind(tabelaEquipe.getSelectionModel().selectedItemProperty().isNull());
        btnExcluirAlocacao.disableProperty().bind(tabelaEquipe.getSelectionModel().selectedItemProperty().isNull());
        tabelaEquipe.setRowFactory(tv -> {
            TableRow<LinhaAlocacao> linha = new TableRow<>();
            linha.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !linha.isEmpty()) {
                    editarAlocacao();
                }
            });
            return linha;
        });

        abas.getSelectionModel().selectedItemProperty().addListener((obs, antes, aba) -> {
            if (aba == abaResumo && obra != null) {
                recarregarResumo();
            }
        });
    }

    /**
     * Prepara a tela para cadastrar uma obra nova.
     */
    public void novaObra() {
        obra = null;
        lblTitulo.setText("Nova obra");
        lblSubtitulo.setText("Preencha os dados e salve para cadastrar alvará, etapas e equipe.");
        caixaStatus.getChildren().clear();
        cbStatus.setItems(FXCollections.observableArrayList(ctx.obras().statusPermitidos(null)));
        cbStatus.setValue(StatusObra.PLANEJADA);
        dpInicio.setValue(LocalDate.now(ctx.relogio()));
        btnExcluirObra.setVisible(false);
        habilitarAbasDependentes(false);
        abas.getSelectionModel().select(abaDados);
        txtNome.requestFocus();
    }

    /**
     * Carrega uma obra existente e seleciona a aba pedida.
     *
     * @param obraId id da obra
     * @param aba    uma das constantes {@code ABA_*}
     */
    public void abrir(String obraId, String aba) {
        habilitarAbasDependentes(false);
        carregar(() -> ctx.obras().obter(obraId), o -> {
            exibirObra(o);
            habilitarAbasDependentes(true);
            abas.getSelectionModel().select(switch (aba == null ? ABA_DADOS : aba) {
                case ABA_ALVARA -> abaAlvara;
                case ABA_ETAPAS -> abaEtapas;
                case ABA_EQUIPE -> abaEquipe;
                case ABA_RESUMO -> abaResumo;
                default -> abaDados;
            });
            recarregarAlvara();
            recarregarEtapas();
            recarregarEquipe();
            recarregarResumo();
        });
    }

    /** Volta para a lista de obras. */
    @FXML
    public void voltar() {
        ctx.navegacao().irParaObras();
    }

    // ------------------------------------------------------------------ Dados

    /** Salva os dados da obra (cria ou atualiza). */
    @FXML
    public void salvarDados() {
        ObraDTO dto;
        try {
            LeitorFormulario leitor = new LeitorFormulario();
            LocalDate inicio = leitor.data("dataInicio", dpInicio);
            LocalDate fim = leitor.data("dataPrevistaFim", dpFim);
            leitor.lancarSeHouverErros();
            dto = new ObraDTO(obra == null ? null : obra.id(), obra == null ? null : obra.criadoEm(),
                    obra == null ? null : obra.atualizadoEm(), false, txtNome.getText(), txtEndereco.getText(),
                    txtCidade.getText(), cbUf.getValue(), txtResponsavel.getText(), inicio, fim, cbStatus.getValue());
        } catch (ValidacaoException e) {
            Alertas.tratar(janela(), e, validacaoDados);
            return;
        }
        boolean nova = obra == null;
        gravar(validacaoDados, () -> ctx.obras().salvar(dto), salva -> {
            exibirObra(salva);
            lblSalvoDados.setText("✓ Salvo às " + LocalTime.now(ctx.relogio()).format(HORA_SALVO));
            if (nova) {
                habilitarAbasDependentes(true);
                recarregarAlvara();
                recarregarEtapas();
                recarregarEquipe();
            }
            recarregarResumo();
        });
    }

    /** Exclui a obra (com confirmação e cascata) e volta para a lista. */
    @FXML
    public void excluirObra() {
        if (obra == null) {
            return;
        }
        String id = obra.id();
        excluirComConfirmacao("Excluir obra",
                "Excluir a obra \"" + obra.nome() + "\"?\n\nO alvará, as etapas (com ocorrências e consumos) e "
                        + "as alocações da obra também serão excluídos.",
                () -> ctx.obras().excluir(id), this::voltar);
    }

    private void exibirObra(ObraDTO o) {
        obra = o;
        lblTitulo.setText(o.nome());
        lblSubtitulo.setText(o.cidade() + "/" + o.uf()
                + (o.responsavelTecnico() == null ? "" : " · Resp. técnico: " + o.responsavelTecnico())
                + " · " + Formatadores.data(o.dataInicio()) + " a " + Formatadores.data(o.dataPrevistaFim()));
        caixaStatus.getChildren().setAll(Componentes.chip(o.status()));
        txtNome.setText(o.nome());
        txtEndereco.setText(o.endereco());
        txtCidade.setText(o.cidade());
        cbUf.setValue(o.uf());
        txtResponsavel.setText(o.responsavelTecnico());
        dpInicio.setValue(o.dataInicio());
        dpFim.setValue(o.dataPrevistaFim());
        cbStatus.setItems(FXCollections.observableArrayList(ctx.obras().statusPermitidos(o.status())));
        cbStatus.setValue(o.status());
        btnExcluirObra.setVisible(true);
        btnAlocar.setDisable(o.status() == StatusObra.CONCLUIDA);
        validacaoDados.limpar();
    }

    private void atualizarDicaStatus() {
        StatusObra atual = obra == null ? null : obra.status();
        StatusObra escolhido = cbStatus.getValue();
        if (escolhido == StatusObra.CONCLUIDA && atual != StatusObra.CONCLUIDA) {
            lblDicaStatus.setText("Só é possível concluir quando todas as etapas estiverem 100%.");
        } else if (atual == StatusObra.CONCLUIDA) {
            lblDicaStatus.setText("Obra concluída: o status não pode mais ser alterado.");
        } else {
            lblDicaStatus.setText("Somente as mudanças de status permitidas são oferecidas.");
        }
    }

    private void habilitarAbasDependentes(boolean habilitar) {
        abaAlvara.setDisable(!habilitar);
        abaEtapas.setDisable(!habilitar);
        abaEquipe.setDisable(!habilitar);
        abaResumo.setDisable(!habilitar);
    }

    // ------------------------------------------------------------------ Alvará

    /** Cadastra ou substitui o alvará da obra. */
    @FXML
    public void salvarAlvara() {
        AlvaraDTO dto;
        try {
            LeitorFormulario leitor = new LeitorFormulario();
            LocalDate emissao = leitor.data("dataEmissao", dpEmissaoAlvara);
            LocalDate validade = leitor.data("dataValidade", dpValidadeAlvara);
            leitor.lancarSeHouverErros();
            dto = new AlvaraDTO(alvara == null ? null : alvara.id(), null, null, false, obra.id(),
                    txtNumeroAlvara.getText(), txtOrgaoAlvara.getText(), emissao, validade);
        } catch (ValidacaoException e) {
            Alertas.tratar(janela(), e, validacaoAlvara);
            return;
        }
        gravar(validacaoAlvara, () -> ctx.alvaras().salvar(dto), salvo -> {
            exibirAlvara(salvo);
            lblSalvoAlvara.setText("✓ Salvo às " + LocalTime.now(ctx.relogio()).format(HORA_SALVO));
        });
    }

    /** Exclui o alvará da obra (com confirmação). */
    @FXML
    public void excluirAlvara() {
        if (alvara == null) {
            return;
        }
        String id = alvara.id();
        excluirComConfirmacao("Excluir alvará", "Excluir o alvará nº " + alvara.numero() + " desta obra?",
                () -> ctx.alvaras().excluir(id), this::recarregarAlvara);
    }

    private void recarregarAlvara() {
        String obraId = obra.id();
        carregar(() -> ctx.alvaras().buscarDaObra(obraId).orElse(null), this::exibirAlvara);
    }

    private void exibirAlvara(AlvaraDTO a) {
        alvara = a;
        validacaoAlvara.limpar();
        lblSalvoAlvara.setText("");
        txtNumeroAlvara.setText(a == null ? "" : a.numero());
        txtOrgaoAlvara.setText(a == null ? "" : a.orgaoEmissor());
        dpEmissaoAlvara.setValue(a == null ? null : a.dataEmissao());
        dpValidadeAlvara.setValue(a == null ? null : a.dataValidade());
        caixaSituacaoAlvara.getChildren().setAll(Componentes.chip(ctx.alvaras().situacao(a)));
        btnExcluirAlvara.setVisible(a != null);
    }

    // ------------------------------------------------------------------ Etapas

    /** Abre o formulário de etapa nova. */
    @FXML
    public void novaEtapa() {
        ctx.navegacao().abrirEtapa(obra.id(), null);
    }

    /** Abre a etapa selecionada. */
    @FXML
    public void abrirEtapa() {
        EtapaDTO etapa = tabelaEtapas.getSelectionModel().getSelectedItem();
        if (etapa != null) {
            ctx.navegacao().abrirEtapa(obra.id(), etapa.id());
        }
    }

    /** Exclui a etapa selecionada (com confirmação e cascata). */
    @FXML
    public void excluirEtapa() {
        EtapaDTO etapa = tabelaEtapas.getSelectionModel().getSelectedItem();
        if (etapa == null) {
            return;
        }
        excluirComConfirmacao("Excluir etapa", "Excluir a etapa \"" + etapa.nome() + "\"?\n\nAs ocorrências e os "
                        + "consumos de material da etapa também serão excluídos.",
                () -> ctx.etapas().excluir(etapa.id()), () -> {
                    recarregarEtapas();
                    recarregarResumo();
                });
    }

    private void recarregarEtapas() {
        String obraId = obra.id();
        carregar(() -> ctx.etapas().listarPorObra(obraId),
                etapas -> tabelaEtapas.setItems(FXCollections.observableArrayList(etapas)));
    }

    // ------------------------------------------------------------------ Equipe

    /** Abre o diálogo para alocar um funcionário na obra. */
    @FXML
    public void alocar() {
        AlocacaoDialogController dialogo = ctx.navegacao().dialogo("AlocacaoDialog.fxml", "Alocar funcionário");
        dialogo.preparar(obra, null);
        dialogo.exibirEAguardar().ifPresent(a -> {
            recarregarEquipe();
            recarregarResumo();
        });
    }

    /** Abre o diálogo para editar a alocação selecionada. */
    @FXML
    public void editarAlocacao() {
        LinhaAlocacao linha = tabelaEquipe.getSelectionModel().getSelectedItem();
        if (linha == null) {
            return;
        }
        AlocacaoDialogController dialogo = ctx.navegacao().dialogo("AlocacaoDialog.fxml", "Editar alocação");
        dialogo.preparar(obra, linha.alocacao());
        dialogo.exibirEAguardar().ifPresent(a -> {
            recarregarEquipe();
            recarregarResumo();
        });
    }

    /** Remove da equipe a alocação selecionada (com confirmação). */
    @FXML
    public void excluirAlocacao() {
        LinhaAlocacao linha = tabelaEquipe.getSelectionModel().getSelectedItem();
        if (linha == null) {
            return;
        }
        excluirComConfirmacao("Remover da equipe", "Remover a alocação de " + linha.nomeFuncionario()
                        + " nesta obra?\n\nPara registrar que ele saiu da obra, prefira editar e informar a data "
                        + "de término.",
                () -> ctx.alocacoes().excluir(linha.alocacao().id()), () -> {
                    recarregarEquipe();
                    recarregarResumo();
                });
    }

    private void recarregarEquipe() {
        String obraId = obra.id();
        carregar(() -> ctx.alocacoes().listarPorObra(obraId),
                linhas -> tabelaEquipe.setItems(FXCollections.observableArrayList(linhas)));
    }

    // ------------------------------------------------------------------ Resumo

    private void recarregarResumo() {
        ObraDTO atual = obra;
        carregar(() -> ctx.resumos().resumir(atual.id()), (ResumoObraDTO resumo) ->
                caixaResumo.getChildren().setAll(VisaoResumo.detalhado(atual, resumo)));
    }
}
