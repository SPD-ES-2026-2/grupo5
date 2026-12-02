package br.ufg.inf.canteiro.desktop.util;

import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.Control;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.Tooltip;
import javafx.util.Duration;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Destaca no formulário os campos recusados por uma {@link ValidacaoException}: aplica a classe CSS
 * {@value #CLASSE_INVALIDO} (borda vermelha) e um {@link Tooltip} com a mensagem. O mapeamento é feito pelo
 * nome do campo no DTO; o destaque some quando o usuário altera o campo.
 */
public class ValidacaoFormulario {

    /** Classe CSS aplicada aos campos inválidos. */
    public static final String CLASSE_INVALIDO = "campo-invalido";

    private final Map<String, Control> campos = new LinkedHashMap<>();
    private final Map<Control, Tooltip> tooltipsOriginais = new LinkedHashMap<>();

    /**
     * Registra um controle como responsável por um campo do DTO.
     *
     * @param nome     nome do campo no DTO (ex.: {@code dataPrevistaFim})
     * @param controle controle que edita o campo
     * @return este objeto, para encadear
     */
    public ValidacaoFormulario campo(String nome, Control controle) {
        campos.put(nome, controle);
        tooltipsOriginais.put(controle, controle.getTooltip());
        if (controle instanceof TextInputControl texto) {
            texto.textProperty().addListener((obs, antes, depois) -> limpar(controle));
        } else if (controle instanceof ComboBoxBase<?> combo) {
            combo.valueProperty().addListener((obs, antes, depois) -> limpar(controle));
        } else if (controle instanceof Spinner<?> spinner) {
            spinner.valueProperty().addListener((obs, antes, depois) -> limpar(controle));
        }
        return this;
    }

    /**
     * Destaca os campos da exceção que estão registrados neste formulário.
     *
     * @param erro exceção de validação
     * @return os erros cujos campos não estão no formulário (para exibir de outra forma)
     */
    public Map<String, String> aplicar(ValidacaoException erro) {
        limpar();
        Map<String, String> naoMapeados = new LinkedHashMap<>();
        boolean focado = false;
        for (Map.Entry<String, String> e : erro.getErros().entrySet()) {
            Control controle = campos.get(e.getKey());
            if (controle == null) {
                naoMapeados.put(e.getKey(), e.getValue());
                continue;
            }
            if (!controle.getStyleClass().contains(CLASSE_INVALIDO)) {
                controle.getStyleClass().add(CLASSE_INVALIDO);
            }
            Tooltip dica = new Tooltip(capitalizar(e.getValue()));
            dica.setShowDelay(Duration.millis(100));
            dica.getStyleClass().add("tooltip-erro");
            controle.setTooltip(dica);
            if (!focado) {
                controle.requestFocus();
                focado = true;
            }
        }
        return naoMapeados;
    }

    /**
     * Remove o destaque de todos os campos.
     */
    public void limpar() {
        campos.values().forEach(this::limpar);
    }

    /**
     * Indica se algum campo está destacado como inválido.
     *
     * @return {@code true} se houver destaque
     */
    public boolean temDestaque() {
        return campos.values().stream().anyMatch(c -> c.getStyleClass().contains(CLASSE_INVALIDO));
    }

    private void limpar(Control controle) {
        if (controle.getStyleClass().remove(CLASSE_INVALIDO)) {
            controle.setTooltip(tooltipsOriginais.get(controle));
        }
    }

    private static String capitalizar(String mensagem) {
        if (mensagem == null || mensagem.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(mensagem.charAt(0)) + mensagem.substring(1) + ".";
    }
}
