package br.ufg.inf.canteiro.desktop.controller;

import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.desktop.Contexto;
import br.ufg.inf.canteiro.desktop.model.LinhaConsumo;
import br.ufg.inf.canteiro.desktop.service.ConsumoService;
import br.ufg.inf.canteiro.desktop.util.Alertas;
import br.ufg.inf.canteiro.desktop.util.Componentes;
import br.ufg.inf.canteiro.desktop.util.Formatadores;
import br.ufg.inf.canteiro.desktop.util.LeitorFormulario;
import br.ufg.inf.canteiro.desktop.util.ValidacaoFormulario;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Controller do detalhe da etapa ({@code EtapaDetalheView}): formulário da etapa com percentual por
 * {@link Slider} e {@link Spinner} (o status é só uma prévia do que o repositório vai derivar) e as abas
 * <b>Ocorrências</b> (1:N, via {@code OcorrenciaDialog}) e <b>Materiais consumidos</b> (N:M, via
 * {@code ConsumoDialog}).
 */
public class EtapaDetalheController extends ControladorBase {

    private static final DateTimeFormatter HORA_SALVO = DateTimeFormatter.ofPattern("HH:mm");

    @FXML
    private VBox raiz;
    @FXML
    private Button btnVoltar;
    @FXML
    private Label lblTitulo;
    @FXML
    private Label lblSubtitulo;
    @FXML
    private StackPane caixaStatus;
    @FXML
    private TextField txtNome;
    @FXML
    private Spinner<Integer> spOrdem;
    @FXML
    private DatePicker dpInicio;
    @FXML
    private DatePicker dpFim;
    @FXML
    private Slider sliderPercentual;
    @FXML
    private Spinner<Integer> spPercentual;
    @FXML
    private StackPane caixaPrevia;
    @FXML
    private Label lblSalvo;
    @FXML
    private Button btnExcluir;
    @FXML
    private TabPane abas;
    @FXML
    private Tab abaOcorrencias;
    @FXML
    private Tab abaConsumos;

    @FXML
    private Button btnEditarOcorrencia;
    @FXML
    private Button btnExcluirOcorrencia;
    @FXML
    private TableView<OcorrenciaDTO> tabelaOcorrencias;
    @FXML
    private TableColumn<OcorrenciaDTO, String> colOcoData;
    @FXML
    private TableColumn<OcorrenciaDTO, String> colOcoTipo;
    @FXML
    private TableColumn<OcorrenciaDTO, Gravidade> colOcoGravidade;
    @FXML
    private TableColumn<OcorrenciaDTO, String> colOcoImpacto;
    @FXML
    private TableColumn<OcorrenciaDTO, String> colOcoDescricao;

    @FXML
    private Button btnEditarConsumo;
    @FXML
    private Button btnExcluirConsumo;
    @FXML
    private TableView<LinhaConsumo> tabelaConsumos;
    @FXML
    private TableColumn<LinhaConsumo, String> colConData;
    @FXML
    private TableColumn<LinhaConsumo, String> colConMaterial;
    @FXML
    private TableColumn<LinhaConsumo, String> colConQuantidade;
    @FXML
    private TableColumn<LinhaConsumo, String> colConCustoUnitario;
    @FXML
    private TableColumn<LinhaConsumo, String> colConCustoTotal;
    @FXML
    private Label lblTotalConsumos;

    private final ValidacaoFormulario validacao = new ValidacaoFormulario();
    private ObraDTO obra;
    private EtapaDTO etapa;

    /**
     * Cria o controller.
     *
     * @param ctx contexto da aplicação
     */
    public EtapaDetalheController(Contexto ctx) {
        super(ctx);
    }

    @Override
    protected Node raiz() {
        return raiz;
    }

    /**
     * Configura campos, o vínculo entre slider e spinner do percentual e as tabelas.
     */
    @FXML
    public void initialize() {
        Componentes.configurarDatas(dpInicio, dpFim);
        spOrdem.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 999, 1));
        spPercentual.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 100, 0, 5));
        sliderPercentual.valueProperty().addListener((obs, antes, depois) -> {
            int valor = (int) Math.round(depois.doubleValue());
            if (spPercentual.getValue() == null || spPercentual.getValue() != valor) {
                spPercentual.getValueFactory().setValue(valor);
            }
        });
        spPercentual.valueProperty().addListener((obs, antes, depois) -> {
            if (depois != null) {
                if ((int) Math.round(sliderPercentual.getValue()) != depois) {
                    sliderPercentual.setValue(depois);
                }
                caixaPrevia.getChildren().setAll(Componentes.chip(ctx.etapas().statusPara(depois)));
            }
        });
        caixaPrevia.getChildren().setAll(Componentes.chip(ctx.etapas().statusPara(0)));
        validacao.campo("nome", txtNome).campo("ordem", spOrdem).campo("dataInicioPrevista", dpInicio)
                .campo("dataFimPrevista", dpFim).campo("percentualConcluido", spPercentual);

        ZoneId fuso = ctx.relogio().getZone();
        Componentes.texto(colOcoData, o -> Formatadores.dataHora(o.dataHora(), fuso));
        Componentes.texto(colOcoTipo, o -> o.tipo().descricao());
        Componentes.grafico(colOcoGravidade, OcorrenciaDTO::gravidade, g -> Componentes.chip(g.descricao(),
                switch (g) {
                    case BAIXA -> "planejada";
                    case MEDIA -> "a-vencer";
                    case ALTA -> "vencido";
                }));
        Componentes.numero(colOcoImpacto, o -> o.impactoDias() + (o.impactoDias() == 1 ? " dia" : " dias"));
        Componentes.texto(colOcoDescricao, OcorrenciaDTO::descricao);
        btnEditarOcorrencia.disableProperty()
                .bind(tabelaOcorrencias.getSelectionModel().selectedItemProperty().isNull());
        btnExcluirOcorrencia.disableProperty()
                .bind(tabelaOcorrencias.getSelectionModel().selectedItemProperty().isNull());
        tabelaOcorrencias.setRowFactory(tv -> linhaComDuploClique(this::editarOcorrencia));

        Componentes.texto(colConData, l -> Formatadores.data(l.consumo().data()));
        Componentes.texto(colConMaterial, LinhaConsumo::nomeMaterial);
        Componentes.numero(colConQuantidade, l -> Formatadores.quantidade(l.consumo().quantidade()) + " "
                + ConsumoService.simbolo(l.unidade()));
        Componentes.numero(colConCustoUnitario, l -> Formatadores.moeda(l.consumo().custoUnitarioNaData()));
        Componentes.numero(colConCustoTotal, l -> Formatadores.moeda(l.custoTotal()));
        btnEditarConsumo.disableProperty().bind(tabelaConsumos.getSelectionModel().selectedItemProperty().isNull());
        btnExcluirConsumo.disableProperty().bind(tabelaConsumos.getSelectionModel().selectedItemProperty().isNull());
        tabelaConsumos.setRowFactory(tv -> linhaComDuploClique(this::editarConsumo));
    }

    /**
     * Carrega a obra e, se informada, a etapa. Sem etapa, prepara o formulário de etapa nova com a próxima
     * ordem livre e o período da obra como sugestão.
     *
     * @param obraId  id da obra
     * @param etapaId id da etapa, ou {@code null} para nova
     */
    public void abrir(String obraId, String etapaId) {
        abaOcorrencias.setDisable(true);
        abaConsumos.setDisable(true);
        carregar(() -> new Dados(ctx.obras().obter(obraId),
                        etapaId == null ? null : ctx.etapas().obter(etapaId),
                        etapaId == null ? ctx.etapas().proximaOrdem(obraId) : 0),
                dados -> {
                    obra = dados.obra();
                    btnVoltar.setText("← " + obra.nome());
                    if (dados.etapa() == null) {
                        exibirNova(dados.proximaOrdem());
                    } else {
                        exibirEtapa(dados.etapa());
                        recarregarOcorrencias();
                        recarregarConsumos();
                    }
                });
    }

    /** Volta para a aba Etapas da obra. */
    @FXML
    public void voltar() {
        if (obra == null) {
            ctx.navegacao().irParaObras();
        } else {
            ctx.navegacao().abrirObra(obra.id(), ObraDetalheController.ABA_ETAPAS);
        }
    }

    /** Salva a etapa (cria ou atualiza); o status é recalculado pelo percentual. */
    @FXML
    public void salvar() {
        EtapaDTO dto;
        try {
            LeitorFormulario leitor = new LeitorFormulario();
            int ordem = leitor.inteiro("ordem", spOrdem.getEditor(), 0);
            int percentual = leitor.inteiro("percentualConcluido", spPercentual.getEditor(), 0);
            LocalDate inicio = leitor.data("dataInicioPrevista", dpInicio);
            LocalDate fim = leitor.data("dataFimPrevista", dpFim);
            leitor.lancarSeHouverErros();
            dto = new EtapaDTO(etapa == null ? null : etapa.id(), etapa == null ? null : etapa.criadoEm(),
                    etapa == null ? null : etapa.atualizadoEm(), false, obra.id(), txtNome.getText(), ordem,
                    inicio, fim, percentual, null);
        } catch (ValidacaoException e) {
            Alertas.tratar(janela(), e, validacao);
            return;
        }
        boolean nova = etapa == null;
        gravar(validacao, () -> ctx.etapas().salvar(dto), salva -> {
            exibirEtapa(salva);
            lblSalvo.setText("✓ Salvo às " + LocalTime.now(ctx.relogio()).format(HORA_SALVO));
            if (nova) {
                recarregarOcorrencias();
                recarregarConsumos();
            }
        });
    }

    /** Exclui a etapa (com confirmação e cascata) e volta para a obra. */
    @FXML
    public void excluir() {
        if (etapa == null) {
            return;
        }
        String id = etapa.id();
        excluirComConfirmacao("Excluir etapa", "Excluir a etapa \"" + etapa.nome() + "\"?\n\nAs ocorrências e os "
                + "consumos de material da etapa também serão excluídos.", () -> ctx.etapas().excluir(id), this::voltar);
    }

    // ------------------------------------------------------------------ ocorrências

    /** Abre o diálogo para registrar uma ocorrência. */
    @FXML
    public void novaOcorrencia() {
        OcorrenciaDialogController dialogo = ctx.navegacao().dialogo("OcorrenciaDialog.fxml", "Registrar ocorrência");
        dialogo.preparar(etapa.id(), null);
        dialogo.exibirEAguardar().ifPresent(o -> recarregarOcorrencias());
    }

    /** Abre o diálogo para editar a ocorrência selecionada. */
    @FXML
    public void editarOcorrencia() {
        OcorrenciaDTO ocorrencia = tabelaOcorrencias.getSelectionModel().getSelectedItem();
        if (ocorrencia == null) {
            return;
        }
        OcorrenciaDialogController dialogo = ctx.navegacao().dialogo("OcorrenciaDialog.fxml", "Editar ocorrência");
        dialogo.preparar(etapa.id(), ocorrencia);
        dialogo.exibirEAguardar().ifPresent(o -> recarregarOcorrencias());
    }

    /** Exclui a ocorrência selecionada (com confirmação). */
    @FXML
    public void excluirOcorrencia() {
        OcorrenciaDTO ocorrencia = tabelaOcorrencias.getSelectionModel().getSelectedItem();
        if (ocorrencia == null) {
            return;
        }
        excluirComConfirmacao("Excluir ocorrência", "Excluir a ocorrência \"" + ocorrencia.tipo().descricao()
                        + "\" de " + Formatadores.dataHora(ocorrencia.dataHora(), ctx.relogio().getZone()) + "?",
                () -> ctx.ocorrencias().excluir(ocorrencia.id()), this::recarregarOcorrencias);
    }

    private void recarregarOcorrencias() {
        String etapaId = etapa.id();
        carregar(() -> ctx.ocorrencias().listarPorEtapa(etapaId),
                lista -> tabelaOcorrencias.setItems(FXCollections.observableArrayList(lista)));
    }

    // ------------------------------------------------------------------ consumos

    /** Abre o diálogo para lançar consumo de material. */
    @FXML
    public void novoConsumo() {
        ConsumoDialogController dialogo = ctx.navegacao().dialogo("ConsumoDialog.fxml", "Lançar consumo de material");
        dialogo.preparar(etapa.id(), null);
        dialogo.exibirEAguardar().ifPresent(c -> recarregarConsumos());
    }

    /** Abre o diálogo para editar o consumo selecionado. */
    @FXML
    public void editarConsumo() {
        LinhaConsumo linha = tabelaConsumos.getSelectionModel().getSelectedItem();
        if (linha == null) {
            return;
        }
        ConsumoDialogController dialogo = ctx.navegacao().dialogo("ConsumoDialog.fxml", "Editar consumo");
        dialogo.preparar(etapa.id(), linha.consumo());
        dialogo.exibirEAguardar().ifPresent(c -> recarregarConsumos());
    }

    /** Exclui o consumo selecionado (com confirmação). */
    @FXML
    public void excluirConsumo() {
        LinhaConsumo linha = tabelaConsumos.getSelectionModel().getSelectedItem();
        if (linha == null) {
            return;
        }
        excluirComConfirmacao("Excluir consumo", "Excluir o lançamento de "
                        + Formatadores.quantidade(linha.consumo().quantidade()) + " "
                        + ConsumoService.simbolo(linha.unidade()) + " de " + linha.nomeMaterial() + "?",
                () -> ctx.consumos().excluir(linha.consumo().id()), this::recarregarConsumos);
    }

    private void recarregarConsumos() {
        String etapaId = etapa.id();
        carregar(() -> ctx.consumos().listarPorEtapa(etapaId), (List<LinhaConsumo> lista) -> {
            tabelaConsumos.setItems(FXCollections.observableArrayList(lista));
            BigDecimal total = lista.stream().map(LinhaConsumo::custoTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            lblTotalConsumos.setText(Formatadores.moeda(total.setScale(2, RoundingMode.HALF_EVEN)));
        });
    }

    // ------------------------------------------------------------------ apoio

    private void exibirNova(int proximaOrdem) {
        etapa = null;
        lblTitulo.setText("Nova etapa");
        lblSubtitulo.setText(obra.nome() + " · salve a etapa para registrar ocorrências e consumos");
        caixaStatus.getChildren().clear();
        spOrdem.getValueFactory().setValue(proximaOrdem);
        dpInicio.setValue(obra.dataInicio());
        dpFim.setValue(obra.dataPrevistaFim());
        spPercentual.getValueFactory().setValue(0);
        btnExcluir.setVisible(false);
        txtNome.requestFocus();
    }

    private void exibirEtapa(EtapaDTO e) {
        etapa = e;
        lblTitulo.setText(e.ordem() + ". " + e.nome());
        lblSubtitulo.setText(obra.nome() + " · previsto de " + Formatadores.data(e.dataInicioPrevista()) + " a "
                + Formatadores.data(e.dataFimPrevista()));
        caixaStatus.getChildren().setAll(Componentes.chip(e.status()));
        txtNome.setText(e.nome());
        spOrdem.getValueFactory().setValue(e.ordem());
        dpInicio.setValue(e.dataInicioPrevista());
        dpFim.setValue(e.dataFimPrevista());
        spPercentual.getValueFactory().setValue(e.percentualConcluido());
        sliderPercentual.setValue(e.percentualConcluido());
        btnExcluir.setVisible(true);
        abaOcorrencias.setDisable(false);
        abaConsumos.setDisable(false);
        validacao.limpar();
    }

    private static <T> TableRow<T> linhaComDuploClique(Runnable acao) {
        TableRow<T> linha = new TableRow<>();
        linha.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !linha.isEmpty()) {
                acao.run();
            }
        });
        return linha;
    }

    /** Dados carregados juntos ao abrir a tela. */
    private record Dados(ObraDTO obra, EtapaDTO etapa, int proximaOrdem) {
    }
}
