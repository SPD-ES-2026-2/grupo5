package br.ufg.inf.canteiro.desktop.controller;

import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.desktop.Contexto;
import br.ufg.inf.canteiro.desktop.util.Alertas;
import br.ufg.inf.canteiro.desktop.util.Componentes;
import br.ufg.inf.canteiro.desktop.util.Formatadores;
import br.ufg.inf.canteiro.desktop.util.LeitorFormulario;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.Callable;

/**
 * Controller do {@code ConsumoDialog}: lança o consumo de um material numa etapa e mostra, enquanto o usuário
 * digita, o custo unitário aplicável e o custo total calculado.
 */
public class ConsumoDialogController extends ControladorDialogo<ConsumoDTO> {

    @FXML
    private ComboBox<MaterialDTO> cbMaterial;
    @FXML
    private DatePicker dpData;
    @FXML
    private TextField txtQuantidade;
    @FXML
    private Label lblUnidade;
    @FXML
    private Label lblCustoUnitario;
    @FXML
    private Label lblCustoTotal;
    @FXML
    private Label lblObsCusto;

    private String etapaId;
    private ConsumoDTO existente;

    /**
     * Cria o controller.
     *
     * @param ctx contexto da aplicação
     */
    public ConsumoDialogController(Contexto ctx) {
        super(ctx);
    }

    /**
     * Configura campos, a prévia de custo e o destaque de validação.
     */
    @FXML
    public void initialize() {
        Componentes.exibirCom(cbMaterial, m -> m.nome() + " (" + m.unidade().simbolo() + ") — "
                + Formatadores.moeda(m.custoUnitario()) + "/" + m.unidade().simbolo());
        Componentes.configurarDatas(dpData);
        cbMaterial.valueProperty().addListener((obs, antes, depois) -> atualizarCusto());
        txtQuantidade.textProperty().addListener((obs, antes, depois) -> atualizarCusto());
        validacao.campo("materialId", cbMaterial).campo("data", dpData).campo("quantidade", txtQuantidade);
    }

    /**
     * Preenche o diálogo para um novo consumo ou para editar um existente e carrega os materiais.
     *
     * @param etapaId  etapa do consumo
     * @param consumo  consumo a editar, ou {@code null} para novo
     */
    public void preparar(String etapaId, ConsumoDTO consumo) {
        this.etapaId = etapaId;
        this.existente = consumo;
        dpData.setValue(consumo == null ? LocalDate.now(ctx.relogio()) : consumo.data());
        txtQuantidade.setText(consumo == null ? "" : Formatadores.quantidade(consumo.quantidade()));
        ctx.tarefas().executar(() -> ctx.consumos().materiais(), lista -> {
            cbMaterial.setItems(FXCollections.observableArrayList(lista));
            if (consumo != null) {
                lista.stream().filter(m -> m.id().equals(consumo.materialId())).findFirst()
                        .ifPresent(cbMaterial::setValue);
            }
            if (lista.isEmpty()) {
                cbMaterial.setPromptText("Cadastre materiais no menu Materiais");
            }
        }, erro -> Alertas.tratar(null, erro, null));
    }

    @Override
    protected Callable<ConsumoDTO> prepararGravacao() {
        LeitorFormulario leitor = new LeitorFormulario();
        LocalDate data = leitor.data("data", dpData);
        BigDecimal quantidade = leitor.decimal("quantidade", txtQuantidade);
        leitor.lancarSeHouverErros();
        MaterialDTO material = cbMaterial.getValue();
        ConsumoDTO dto = new ConsumoDTO(existente == null ? null : existente.id(),
                existente == null ? null : existente.criadoEm(), existente == null ? null : existente.atualizadoEm(),
                false, material == null ? null : material.id(), etapaId, data, quantidade, null);
        return () -> ctx.consumos().salvar(dto);
    }

    private void atualizarCusto() {
        MaterialDTO material = cbMaterial.getValue();
        if (material == null) {
            lblUnidade.setText("");
            lblCustoUnitario.setText("—");
            lblCustoTotal.setText(Formatadores.moeda(BigDecimal.ZERO.setScale(2)));
            return;
        }
        BigDecimal custoUnitario = ctx.consumos().custoUnitarioAplicavel(existente, material);
        boolean snapshot = existente != null && material.id().equals(existente.materialId());
        lblUnidade.setText(material.unidade().simbolo());
        lblCustoUnitario.setText(Formatadores.moeda(custoUnitario) + " / " + material.unidade().simbolo()
                + (snapshot ? " (custo registrado no lançamento)" : ""));
        BigDecimal quantidade;
        try {
            quantidade = Formatadores.lerDecimal(txtQuantidade.getText());
        } catch (IllegalArgumentException e) {
            quantidade = null;
        }
        lblCustoTotal.setText(Formatadores.moeda(ctx.consumos().custoPrevisto(custoUnitario, quantidade)));
        lblObsCusto.setText(snapshot
                ? "Ao editar mantendo o material, o custo unitário registrado no lançamento é preservado."
                : "O custo unitário é copiado do cadastro do material no lançamento; reajustes posteriores não "
                + "alteram este consumo.");
    }
}
