package br.ufg.inf.canteiro.desktop.controller;

import br.ufg.inf.canteiro.comum.dominio.SituacaoAlvara;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.desktop.Contexto;
import br.ufg.inf.canteiro.desktop.model.CartaoObra;
import br.ufg.inf.canteiro.desktop.util.Formatadores;
import br.ufg.inf.canteiro.desktop.util.VisaoResumo;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

/**
 * Controller do painel ({@code PainelView}), somente leitura: indicadores gerais e um card por obra com o
 * {@code ResumoObraDTO} (percentual geral, previsão ajustada, custo de materiais, equipe e alvará). Clicar num
 * card abre a aba Resumo da obra.
 */
public class PainelController extends ControladorBase {

    @FXML
    private VBox raiz;
    @FXML
    private Label lblSubtitulo;
    @FXML
    private HBox caixaKpis;
    @FXML
    private FlowPane cartoes;
    @FXML
    private Label lblVazio;

    /**
     * Cria o controller.
     *
     * @param ctx contexto da aplicação
     */
    public PainelController(Contexto ctx) {
        super(ctx);
    }

    @Override
    protected Node raiz() {
        return raiz;
    }

    /**
     * Carrega os cards.
     */
    @FXML
    public void initialize() {
        atualizar();
    }

    /** Recalcula os resumos e redesenha o painel. */
    @FXML
    public void atualizar() {
        carregar(() -> ctx.resumos().painel(), this::exibir);
    }

    private void exibir(List<CartaoObra> lista) {
        cartoes.getChildren().clear();
        for (CartaoObra cartao : lista) {
            cartoes.getChildren().add(VisaoResumo.cartao(cartao,
                    () -> ctx.navegacao().abrirObra(cartao.obra().id(), ObraDetalheController.ABA_RESUMO)));
        }
        boolean vazio = lista.isEmpty();
        lblVazio.setVisible(vazio);
        lblVazio.setManaged(vazio);

        long andamento = lista.stream().filter(c -> c.obra().status() == StatusObra.EM_ANDAMENTO).count();
        BigDecimal custo = lista.stream().map(c -> c.resumo().custoMateriais()).reduce(BigDecimal.ZERO,
                BigDecimal::add);
        int equipe = lista.stream().mapToInt(c -> c.resumo().funcionariosAlocadosHoje()).sum();
        long alertasAlvara = lista.stream()
                .filter(c -> c.obra().status() != StatusObra.CONCLUIDA)
                .map(c -> c.resumo().situacaoAlvara())
                .filter(s -> s != SituacaoAlvara.VIGENTE)
                .count();
        caixaKpis.getChildren().setAll(
                kpi("OBRAS", String.valueOf(lista.size()), andamento + " em andamento"),
                kpi("CUSTO DE MATERIAIS", Formatadores.moeda(custo), "todas as obras"),
                kpi("EQUIPE HOJE", String.valueOf(equipe), "alocações vigentes"),
                kpi("ALVARÁS COM ATENÇÃO", String.valueOf(alertasAlvara), "a vencer, vencidos ou ausentes"));
        lblSubtitulo.setText("Visão geral das obras · atualizado às "
                + Formatadores.hora(ctx.relogio().instant(), ctx.relogio().getZone()));
    }

    private static Node kpi(String rotulo, String valor, String detalhe) {
        Label titulo = new Label(rotulo);
        titulo.getStyleClass().add("kpi-rotulo");
        Label numero = new Label(valor);
        numero.getStyleClass().add("kpi-valor");
        Label texto = new Label(detalhe);
        texto.getStyleClass().add("dica");
        VBox caixa = new VBox(titulo, numero, texto);
        caixa.getStyleClass().addAll("cartao", "kpi");
        caixa.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(caixa, Priority.ALWAYS);
        return caixa;
    }
}
