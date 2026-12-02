package br.ufg.inf.canteiro.desktop.util;

import br.ufg.inf.canteiro.comum.dominio.SituacaoAlvara;
import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.util.Callback;
import javafx.util.StringConverter;

import java.util.Locale;
import java.util.function.Function;

/**
 * Pequenos componentes visuais reutilizados pelas telas: chips de status, células de tabela formatadas,
 * barras de progresso e configuração de combos e seletores de data no padrão brasileiro.
 */
public final class Componentes {

    private Componentes() {
    }

    /**
     * Cria um chip (etiqueta arredondada) com a classe CSS {@code chip-<variante>}.
     *
     * @param texto    texto do chip
     * @param variante variante visual (ex.: {@code em-andamento}, {@code vencido})
     * @return o chip
     */
    public static Label chip(String texto, String variante) {
        Label chip = new Label(texto);
        chip.getStyleClass().addAll("chip", "chip-" + variante);
        chip.setMinWidth(Label.USE_PREF_SIZE);
        return chip;
    }

    /**
     * Chip do status de uma obra.
     *
     * @param status status
     * @return o chip
     */
    public static Label chip(StatusObra status) {
        return chip(status.descricao(), variante(status.name()));
    }

    /**
     * Chip do status de uma etapa.
     *
     * @param status status
     * @return o chip
     */
    public static Label chip(StatusEtapa status) {
        return chip(status.descricao(), variante(status.name()));
    }

    /**
     * Chip da situação de um alvará.
     *
     * @param situacao situação
     * @return o chip
     */
    public static Label chip(SituacaoAlvara situacao) {
        return chip(situacao.descricao(), variante(situacao.name()));
    }

    /**
     * Converte o nome de uma constante de enum na variante CSS ({@code EM_ANDAMENTO} → {@code em-andamento}).
     *
     * @param nomeConstante nome da constante
     * @return variante CSS
     */
    public static String variante(String nomeConstante) {
        return nomeConstante.toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /**
     * Barra de progresso de 0 a 100%, verde quando completa.
     *
     * @param percentual percentual (0 a 100)
     * @return a barra
     */
    public static ProgressBar progresso(int percentual) {
        ProgressBar barra = new ProgressBar(percentual / 100.0);
        barra.setMaxWidth(Double.MAX_VALUE);
        if (percentual >= 100) {
            barra.getStyleClass().add("completo");
        }
        return barra;
    }

    /**
     * Define uma coluna de tabela cujo valor é calculado a partir da linha.
     *
     * @param coluna coluna
     * @param valor  função que extrai o valor exibido
     * @param <S>    tipo da linha
     * @param <T>    tipo do valor
     */
    public static <S, T> void valor(TableColumn<S, T> coluna, Function<S, T> valor) {
        coluna.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(valor.apply(c.getValue())));
    }

    /**
     * Define uma coluna de texto calculado a partir da linha.
     *
     * @param coluna coluna
     * @param texto  função que monta o texto exibido
     * @param <S>    tipo da linha
     */
    public static <S> void texto(TableColumn<S, String> coluna, Function<S, String> texto) {
        valor(coluna, texto);
    }

    /**
     * Define uma coluna de texto alinhada à direita (números e valores).
     *
     * @param coluna coluna
     * @param texto  função que monta o texto exibido
     * @param <S>    tipo da linha
     */
    public static <S> void numero(TableColumn<S, String> coluna, Function<S, String> texto) {
        valor(coluna, texto);
        coluna.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean vazio) {
                super.updateItem(item, vazio);
                setText(vazio ? null : item);
                if (!getStyleClass().contains("numero")) {
                    getStyleClass().add("numero");
                }
            }
        });
    }

    /**
     * Define uma coluna que exibe um nó gráfico (chip, barra) montado a partir do valor.
     *
     * @param coluna   coluna
     * @param valor    função que extrai o valor da linha
     * @param grafico  função que monta o nó a partir do valor
     * @param <S>      tipo da linha
     * @param <T>      tipo do valor
     */
    public static <S, T> void grafico(TableColumn<S, T> coluna, Function<S, T> valor,
                                      Function<T, javafx.scene.Node> grafico) {
        valor(coluna, valor);
        coluna.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(T item, boolean vazio) {
                super.updateItem(item, vazio);
                setText(null);
                setGraphic(vazio || item == null ? null : grafico.apply(item));
            }
        });
    }

    /**
     * Define uma coluna de percentual com barra de progresso e o número ao lado.
     *
     * @param coluna     coluna
     * @param percentual função que extrai o percentual da linha
     * @param <S>        tipo da linha
     */
    public static <S> void percentual(TableColumn<S, Integer> coluna, Function<S, Integer> percentual) {
        grafico(coluna, percentual, p -> {
            ProgressBar barra = progresso(p);
            barra.getStyleClass().add("progresso-tabela");
            barra.setPrefWidth(90);
            HBox.setHgrow(barra, Priority.ALWAYS);
            Label rotulo = new Label(Formatadores.percentual(p));
            rotulo.setMinWidth(38);
            rotulo.setAlignment(Pos.CENTER_RIGHT);
            HBox caixa = new HBox(8, barra, rotulo);
            caixa.setAlignment(Pos.CENTER_LEFT);
            return caixa;
        });
    }

    /**
     * Configura um combo para exibir os itens com o texto informado. Um item nulo (ex.: "Todos") é exibido
     * pelo texto que a função devolver para {@code null}, se ela o aceitar.
     *
     * @param combo combo
     * @param texto função que monta o texto de cada item
     * @param <T>   tipo do item
     */
    public static <T> void exibirCom(ComboBox<T> combo, Function<T, String> texto) {
        Callback<javafx.scene.control.ListView<T>, ListCell<T>> fabrica = lv -> new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean vazio) {
                super.updateItem(item, vazio);
                setText(vazio ? null : textoSeguro(texto, item));
            }
        };
        combo.setCellFactory(fabrica);
        combo.setButtonCell(fabrica.call(null));
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(T item) {
                String t = textoSeguro(texto, item);
                return t == null ? "" : t;
            }

            @Override
            public T fromString(String s) {
                return null;
            }
        });
    }

    private static <T> String textoSeguro(Function<T, String> texto, T item) {
        if (item != null) {
            return texto.apply(item);
        }
        try {
            return texto.apply(null);
        } catch (NullPointerException e) {
            return null;
        }
    }

    /**
     * Configura um seletor de data no formato {@code dd/MM/yyyy} com dica de preenchimento.
     *
     * @param seletores seletores de data
     */
    public static void configurarDatas(DatePicker... seletores) {
        for (DatePicker seletor : seletores) {
            seletor.setConverter(Formatadores.conversorData());
            seletor.setPromptText("dd/mm/aaaa");
            seletor.setMaxWidth(Double.MAX_VALUE);
        }
    }
}
