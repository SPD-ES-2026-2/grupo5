package br.ufg.inf.canteiro.desktop.controller;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.desktop.Contexto;
import br.ufg.inf.canteiro.desktop.util.Alertas;
import br.ufg.inf.canteiro.desktop.util.Componentes;
import br.ufg.inf.canteiro.desktop.util.LeitorFormulario;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;

import java.time.LocalDate;
import java.util.concurrent.Callable;

/**
 * Controller do {@code AlocacaoDialog}: aloca um funcionário ativo na obra, com a função exercida e o período.
 * Ao escolher o funcionário, a função cadastral dele é sugerida como função na obra.
 */
public class AlocacaoDialogController extends ControladorDialogo<AlocacaoDTO> {

    @FXML
    private Label lblObra;
    @FXML
    private ComboBox<FuncionarioDTO> cbFuncionario;
    @FXML
    private ComboBox<Funcao> cbFuncao;
    @FXML
    private DatePicker dpInicio;
    @FXML
    private DatePicker dpFim;

    private ObraDTO obra;
    private AlocacaoDTO existente;

    /**
     * Cria o controller.
     *
     * @param ctx contexto da aplicação
     */
    public AlocacaoDialogController(Contexto ctx) {
        super(ctx);
    }

    /**
     * Configura combos, datas e o destaque de validação.
     */
    @FXML
    public void initialize() {
        Componentes.exibirCom(cbFuncionario, f -> f.nome() + " — " + f.funcao().descricao()
                + (f.ativo() ? "" : " (inativo)"));
        cbFuncao.setItems(FXCollections.observableArrayList(Funcao.values()));
        Componentes.exibirCom(cbFuncao, Funcao::descricao);
        Componentes.configurarDatas(dpInicio, dpFim);
        cbFuncionario.valueProperty().addListener((obs, antes, depois) -> {
            if (depois != null && (cbFuncao.getValue() == null
                    || (antes != null && cbFuncao.getValue() == antes.funcao()))) {
                cbFuncao.setValue(depois.funcao());
            }
        });
        validacao.campo("funcionarioId", cbFuncionario).campo("funcaoNaObra", cbFuncao)
                .campo("dataInicio", dpInicio).campo("dataFim", dpFim);
    }

    /**
     * Preenche o diálogo para uma nova alocação ou para editar uma existente e carrega os funcionários.
     *
     * @param obra      obra da alocação
     * @param alocacao  alocação a editar, ou {@code null} para nova
     */
    public void preparar(ObraDTO obra, AlocacaoDTO alocacao) {
        this.obra = obra;
        this.existente = alocacao;
        lblObra.setText("Obra: " + obra.nome());
        if (alocacao == null) {
            dpInicio.setValue(LocalDate.now(ctx.relogio()));
        } else {
            cbFuncao.setValue(alocacao.funcaoNaObra());
            dpInicio.setValue(alocacao.dataInicio());
            dpFim.setValue(alocacao.dataFim());
        }
        String atualId = alocacao == null ? null : alocacao.funcionarioId();
        ctx.tarefas().executar(() -> ctx.alocacoes().funcionariosParaAlocar(atualId), lista -> {
            Funcao funcaoAtual = cbFuncao.getValue();
            cbFuncionario.setItems(FXCollections.observableArrayList(lista));
            if (atualId != null) {
                lista.stream().filter(f -> f.id().equals(atualId)).findFirst().ifPresent(cbFuncionario::setValue);
                cbFuncao.setValue(funcaoAtual);
            }
            if (lista.isEmpty()) {
                cbFuncionario.setPromptText("Nenhum funcionário ativo cadastrado");
            }
        }, erro -> Alertas.tratar(raiz().getScene() == null ? null : raiz().getScene().getWindow(), erro, null));
    }

    @Override
    protected Callable<AlocacaoDTO> prepararGravacao() {
        LeitorFormulario leitor = new LeitorFormulario();
        LocalDate inicio = leitor.data("dataInicio", dpInicio);
        LocalDate fim = leitor.data("dataFim", dpFim);
        leitor.lancarSeHouverErros();
        FuncionarioDTO funcionario = cbFuncionario.getValue();
        AlocacaoDTO dto = new AlocacaoDTO(existente == null ? null : existente.id(),
                existente == null ? null : existente.criadoEm(), existente == null ? null : existente.atualizadoEm(),
                false, funcionario == null ? null : funcionario.id(), obra.id(), cbFuncao.getValue(), inicio, fim);
        return () -> ctx.alocacoes().salvar(dto);
    }
}
