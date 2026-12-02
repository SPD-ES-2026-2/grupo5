package br.ufg.inf.canteiro.desktop.util;

import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.ResumoObraDTO;
import br.ufg.inf.canteiro.desktop.model.CartaoObra;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Monta as visualizações do {@link ResumoObraDTO}: o card compacto do painel e a visão detalhada da aba
 * "Resumo" da obra. Só lê o resumo já calculado; não acessa o banco.
 */
public final class VisaoResumo {

    private VisaoResumo() {
    }

    /**
     * Card de uma obra no painel.
     *
     * @param cartao  obra e resumo
     * @param aoAbrir ação executada ao clicar no card
     * @return o card
     */
    public static Node cartao(CartaoObra cartao, Runnable aoAbrir) {
        ObraDTO obra = cartao.obra();
        ResumoObraDTO r = cartao.resumo();

        Label nome = new Label(obra.nome());
        nome.getStyleClass().add("cartao-obra-nome");
        nome.setWrapText(true);
        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);
        HBox topo = new HBox(8, nome, espaco, Componentes.chip(obra.status()));
        topo.setAlignment(Pos.TOP_LEFT);

        Label local = new Label(obra.cidade() + "/" + obra.uf());
        local.getStyleClass().add("texto-suave");

        ProgressBar barra = Componentes.progresso(r.percentualGeral());
        HBox.setHgrow(barra, Priority.ALWAYS);
        Label percentual = new Label(Formatadores.percentual(r.percentualGeral()));
        percentual.getStyleClass().add("metrica-valor");
        percentual.setMinWidth(Region.USE_PREF_SIZE);
        HBox progresso = new HBox(10, barra, percentual);
        progresso.setAlignment(Pos.CENTER_LEFT);

        GridPane grade = new GridPane();
        grade.setHgap(16);
        grade.setVgap(10);
        grade.add(metrica("Previsão ajustada", previsao(r)), 0, 0);
        grade.add(metrica("Custo de materiais", new Label(Formatadores.moeda(r.custoMateriais()))), 1, 0);
        grade.add(metrica("Equipe hoje", new Label(pessoas(r.funcionariosAlocadosHoje()))), 0, 1);
        grade.add(metrica("Alvará", Componentes.chip(r.situacaoAlvara())), 1, 1);
        grade.getColumnConstraints().addAll(colunaMetade(), colunaMetade());

        Region separador = new Region();
        separador.getStyleClass().add("separador-cartao");
        Label etapas = new Label(textoEtapas(r));
        etapas.getStyleClass().add("texto-suave");
        etapas.setWrapText(true);

        VBox card = new VBox(topo, local, progresso, grade, separador, etapas);
        card.getStyleClass().addAll("cartao", "cartao-obra");
        card.setOnMouseClicked(e -> aoAbrir.run());
        return card;
    }

    /**
     * Visão detalhada do resumo, exibida na aba "Resumo" da obra.
     *
     * @param obra obra
     * @param r    resumo calculado
     * @return a visão
     */
    public static Node detalhado(ObraDTO obra, ResumoObraDTO r) {
        ProgressBar barra = Componentes.progresso(r.percentualGeral());
        Label percentual = new Label(Formatadores.percentual(r.percentualGeral()));
        percentual.getStyleClass().add("metrica-grande");
        VBox cardProgresso = cartaoMetrica("Progresso geral", percentual, barra);

        Label previsao = new Label(Formatadores.data(r.dataPrevistaAjustada()));
        previsao.getStyleClass().add("metrica-grande");
        Label detalhePrevisao = new Label(r.diasDeImpacto() == 0
                ? "Sem atraso registrado (prevista " + Formatadores.data(obra.dataPrevistaFim()) + ")"
                : "+" + r.diasDeImpacto() + " dia(s) de impacto sobre " + Formatadores.data(obra.dataPrevistaFim()));
        detalhePrevisao.getStyleClass().add(r.diasDeImpacto() == 0 ? "texto-suave" : "metrica-alerta");
        detalhePrevisao.setWrapText(true);
        VBox cardPrevisao = cartaoMetrica("Previsão ajustada", previsao, detalhePrevisao);

        Label custo = new Label(Formatadores.moeda(r.custoMateriais()));
        custo.getStyleClass().add("metrica-grande");
        Label detalheCusto = new Label("soma dos consumos de todas as etapas");
        detalheCusto.getStyleClass().add("texto-suave");
        VBox cardCusto = cartaoMetrica("Custo de materiais", custo, detalheCusto);

        Label equipe = new Label(String.valueOf(r.funcionariosAlocadosHoje()));
        equipe.getStyleClass().add("metrica-grande");
        Label detalheEquipe = new Label(r.funcionariosAlocadosHoje() == 1 ? "funcionário alocado hoje"
                : "funcionários alocados hoje");
        detalheEquipe.getStyleClass().add("texto-suave");
        VBox cardEquipe = cartaoMetrica("Equipe", equipe, detalheEquipe);

        HBox linha1 = new HBox(16, cardProgresso, cardPrevisao, cardCusto, cardEquipe);
        linha1.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));

        HBox contagens = new HBox(24);
        for (StatusEtapa status : StatusEtapa.values()) {
            Label numero = new Label(String.valueOf(r.etapasPorStatus().getOrDefault(status, 0)));
            numero.getStyleClass().add("metrica-grande");
            contagens.getChildren().add(new VBox(4, numero, Componentes.chip(status)));
        }
        VBox cardEtapas = cartaoMetrica("Etapas por status", contagens);

        Label alvara = Componentes.chip(r.situacaoAlvara());
        Label impacto = new Label(r.diasDeImpacto() + " dia(s)");
        impacto.getStyleClass().add("metrica-valor");
        VBox cardOutros = cartaoMetrica("Alvará e ocorrências",
                metrica("Situação do alvará", alvara),
                metrica("Impacto acumulado das ocorrências", impacto));
        ((VBox) cardOutros).setSpacing(10);

        HBox linha2 = new HBox(16, cardEtapas, cardOutros);
        linha2.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));

        return new VBox(16, linha1, linha2);
    }

    /**
     * Texto curto com a contagem de etapas por status (ex.: "2 concluídas · 1 em andamento").
     *
     * @param r resumo
     * @return texto para exibição
     */
    public static String textoEtapas(ResumoObraDTO r) {
        int concluidas = r.etapasPorStatus().getOrDefault(StatusEtapa.CONCLUIDA, 0);
        int andamento = r.etapasPorStatus().getOrDefault(StatusEtapa.EM_ANDAMENTO, 0);
        int naoIniciadas = r.etapasPorStatus().getOrDefault(StatusEtapa.NAO_INICIADA, 0);
        if (concluidas + andamento + naoIniciadas == 0) {
            return "Nenhuma etapa cadastrada";
        }
        return concluidas + (concluidas == 1 ? " concluída" : " concluídas") + " · "
                + andamento + " em andamento · "
                + naoIniciadas + (naoIniciadas == 1 ? " não iniciada" : " não iniciadas");
    }

    private static Label previsao(ResumoObraDTO r) {
        Label rotulo = new Label(Formatadores.data(r.dataPrevistaAjustada())
                + (r.diasDeImpacto() > 0 ? "  (+" + r.diasDeImpacto() + "d)" : ""));
        if (r.diasDeImpacto() > 0) {
            rotulo.getStyleClass().add("metrica-alerta");
        }
        return rotulo;
    }

    private static String pessoas(int quantidade) {
        return quantidade == 1 ? "1 pessoa" : quantidade + " pessoas";
    }

    private static VBox metrica(String rotulo, Node valor) {
        Label titulo = new Label(rotulo);
        titulo.getStyleClass().add("metrica-rotulo");
        if (valor instanceof Label label && !label.getStyleClass().contains("chip")) {
            label.getStyleClass().add("metrica-valor");
        }
        VBox caixa = new VBox(3, titulo, valor);
        caixa.getStyleClass().add("metrica");
        return caixa;
    }

    private static VBox cartaoMetrica(String rotulo, Node... conteudo) {
        Label titulo = new Label(rotulo);
        titulo.getStyleClass().add("metrica-rotulo");
        VBox card = new VBox(8, titulo);
        card.getChildren().addAll(conteudo);
        card.getStyleClass().add("cartao");
        card.setMinWidth(170);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private static javafx.scene.layout.ColumnConstraints colunaMetade() {
        javafx.scene.layout.ColumnConstraints c = new javafx.scene.layout.ColumnConstraints();
        c.setPercentWidth(50);
        return c;
    }
}
