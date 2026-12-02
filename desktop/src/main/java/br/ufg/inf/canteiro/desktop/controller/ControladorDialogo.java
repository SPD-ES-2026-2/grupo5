package br.ufg.inf.canteiro.desktop.controller;

import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.desktop.Contexto;
import br.ufg.inf.canteiro.desktop.util.Alertas;
import br.ufg.inf.canteiro.desktop.util.ValidacaoFormulario;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.stage.Window;

import java.util.Optional;
import java.util.concurrent.Callable;

/**
 * Base dos diálogos de cadastro (alocação, consumo, ocorrência). O botão "Salvar" não fecha o diálogo
 * imediatamente: lê o formulário, grava em segundo plano e só fecha se der certo; em caso de erro de validação
 * destaca os campos e mantém o diálogo aberto.
 *
 * @param <T> tipo do registro gravado
 */
public abstract class ControladorDialogo<T> {

    /** Botão de confirmação dos diálogos. */
    public static final ButtonType SALVAR = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
    /** Botão de cancelamento dos diálogos. */
    public static final ButtonType CANCELAR = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);

    /** Contexto da aplicação. */
    protected final Contexto ctx;
    /** Destaque de campos inválidos do formulário do diálogo. */
    protected final ValidacaoFormulario validacao = new ValidacaoFormulario();
    /** Diálogo controlado. */
    protected Dialog<ButtonType> dialogo;
    private T resultado;

    /**
     * Cria o controller.
     *
     * @param ctx contexto da aplicação
     */
    protected ControladorDialogo(Contexto ctx) {
        this.ctx = ctx;
    }

    /**
     * Liga o controller ao diálogo: adiciona os botões e intercepta o "Salvar" (chamado pela navegação).
     *
     * @param dialogo diálogo criado a partir do FXML
     */
    public void configurar(Dialog<ButtonType> dialogo) {
        this.dialogo = dialogo;
        dialogo.getDialogPane().getButtonTypes().setAll(SALVAR, CANCELAR);
        Button salvar = (Button) dialogo.getDialogPane().lookupButton(SALVAR);
        salvar.addEventFilter(ActionEvent.ACTION, evento -> {
            evento.consume();
            salvar(salvar);
        });
    }

    /**
     * Exibe o diálogo e espera o usuário salvar ou cancelar.
     *
     * @return o registro gravado, ou vazio se o usuário cancelou
     */
    public Optional<T> exibirEAguardar() {
        dialogo.showAndWait();
        return Optional.ofNullable(resultado);
    }

    /**
     * Lê o formulário (na thread da interface) e devolve a gravação a executar em segundo plano.
     *
     * @return gravação que devolve o registro gravado
     * @throws ValidacaoException se algum campo não puder ser lido
     */
    protected abstract Callable<T> prepararGravacao();

    /**
     * Nó raiz do conteúdo do diálogo.
     *
     * @return nó raiz
     */
    protected Node raiz() {
        return dialogo.getDialogPane();
    }

    private void salvar(Button botao) {
        validacao.limpar();
        Window janela = dialogo.getDialogPane().getScene().getWindow();
        Callable<T> gravacao;
        try {
            gravacao = prepararGravacao();
        } catch (ValidacaoException e) {
            Alertas.tratar(janela, e, validacao);
            return;
        }
        botao.setDisable(true);
        ctx.tarefas().executar(gravacao, gravado -> {
            resultado = gravado;
            dialogo.setResult(SALVAR);
            dialogo.close();
        }, erro -> {
            botao.setDisable(false);
            Alertas.tratar(janela, erro, validacao);
        });
    }
}
