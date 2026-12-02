package br.ufg.inf.canteiro.desktop.controller;

import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dominio.TipoOcorrencia;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.desktop.Contexto;
import br.ufg.inf.canteiro.desktop.util.Componentes;
import br.ufg.inf.canteiro.desktop.util.Formatadores;
import br.ufg.inf.canteiro.desktop.util.LeitorFormulario;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.concurrent.Callable;

/**
 * Controller do {@code OcorrenciaDialog}: registra uma ocorrência da etapa (chuva, atraso de material,
 * acidente...) com data e hora, gravidade, impacto no prazo e descrição.
 */
public class OcorrenciaDialogController extends ControladorDialogo<OcorrenciaDTO> {

    @FXML
    private DatePicker dpData;
    @FXML
    private TextField txtHora;
    @FXML
    private ComboBox<TipoOcorrencia> cbTipo;
    @FXML
    private ComboBox<Gravidade> cbGravidade;
    @FXML
    private Spinner<Integer> spImpacto;
    @FXML
    private Label lblDica;
    @FXML
    private TextArea txtDescricao;

    private String etapaId;
    private OcorrenciaDTO existente;

    /**
     * Cria o controller.
     *
     * @param ctx contexto da aplicação
     */
    public OcorrenciaDialogController(Contexto ctx) {
        super(ctx);
    }

    /**
     * Configura campos e o destaque de validação.
     */
    @FXML
    public void initialize() {
        Componentes.configurarDatas(dpData);
        cbTipo.setItems(FXCollections.observableArrayList(TipoOcorrencia.values()));
        Componentes.exibirCom(cbTipo, TipoOcorrencia::descricao);
        cbGravidade.setItems(FXCollections.observableArrayList(Gravidade.values()));
        Componentes.exibirCom(cbGravidade, Gravidade::descricao);
        spImpacto.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 365, 0));
        cbTipo.valueProperty().addListener((obs, antes, tipo) -> lblDica.setText(tipo == TipoOcorrencia.ACIDENTE
                ? "Acidentes exigem gravidade média ou alta." : "Dias de atraso que a ocorrência causa na obra."));
        lblDica.setText("Dias de atraso que a ocorrência causa na obra.");
        validacao.campo("dataHora", dpData).campo("hora", txtHora).campo("tipo", cbTipo)
                .campo("gravidade", cbGravidade).campo("impactoDias", spImpacto).campo("descricao", txtDescricao);
    }

    /**
     * Preenche o diálogo para uma nova ocorrência (agora) ou para editar uma existente.
     *
     * @param etapaId    etapa da ocorrência
     * @param ocorrencia ocorrência a editar, ou {@code null} para nova
     */
    public void preparar(String etapaId, OcorrenciaDTO ocorrencia) {
        this.etapaId = etapaId;
        this.existente = ocorrencia;
        ZoneId fuso = ctx.relogio().getZone();
        Instant quando = ocorrencia == null ? ctx.relogio().instant() : ocorrencia.dataHora();
        dpData.setValue(LocalDate.ofInstant(quando, fuso));
        txtHora.setText(Formatadores.hora(quando, fuso));
        if (ocorrencia == null) {
            cbGravidade.setValue(Gravidade.BAIXA);
        } else {
            cbTipo.setValue(ocorrencia.tipo());
            cbGravidade.setValue(ocorrencia.gravidade());
            spImpacto.getValueFactory().setValue(ocorrencia.impactoDias());
            txtDescricao.setText(ocorrencia.descricao());
        }
    }

    @Override
    protected Callable<OcorrenciaDTO> prepararGravacao() {
        LeitorFormulario leitor = new LeitorFormulario();
        LocalDate data = leitor.data("dataHora", dpData);
        LocalTime hora = leitor.hora("hora", txtHora);
        int impacto = leitor.inteiro("impactoDias", spImpacto.getEditor(), 0);
        if (data != null && hora == null && txtHora.getText().isBlank()) {
            leitor.erro("hora", "é obrigatória");
        }
        leitor.lancarSeHouverErros();
        Instant dataHora = data == null ? null : Formatadores.instante(data, hora, ctx.relogio().getZone());
        OcorrenciaDTO dto = new OcorrenciaDTO(existente == null ? null : existente.id(),
                existente == null ? null : existente.criadoEm(), existente == null ? null : existente.atualizadoEm(),
                false, etapaId, dataHora, cbTipo.getValue(), cbGravidade.getValue(), txtDescricao.getText(), impacto);
        return () -> ctx.ocorrencias().salvar(dto);
    }
}
