package br.ufg.inf.canteiro.desktop.controller;

import br.ufg.inf.canteiro.desktop.Contexto;
import br.ufg.inf.canteiro.desktop.util.Alertas;
import br.ufg.inf.canteiro.desktop.util.ValidacaoFormulario;
import javafx.scene.Node;
import javafx.stage.Window;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Base dos controllers de tela: acesso ao {@link Contexto} e atalhos para rodar trabalho de banco em segundo
 * plano com tratamento padronizado de erros.
 */
public abstract class ControladorBase {

    /** Contexto da aplicação (services, navegação, tarefas). */
    protected final Contexto ctx;

    /**
     * Cria o controller.
     *
     * @param ctx contexto da aplicação
     */
    protected ControladorBase(Contexto ctx) {
        this.ctx = ctx;
    }

    /**
     * Nó raiz da tela, usado para descobrir a janela dona dos alertas.
     *
     * @return nó raiz
     */
    protected abstract Node raiz();

    /**
     * Janela que contém a tela.
     *
     * @return janela, ou {@code null} se a tela ainda não estiver exibida
     */
    protected Window janela() {
        Node raiz = raiz();
        return raiz == null || raiz.getScene() == null ? ctx.navegacao().janela() : raiz.getScene().getWindow();
    }

    /**
     * Executa uma leitura em segundo plano; erros viram alertas.
     *
     * @param trabalho leitura no banco
     * @param sucesso  recebe o resultado na thread da interface
     * @param <T>      tipo do resultado
     */
    protected <T> void carregar(Callable<T> trabalho, Consumer<T> sucesso) {
        ctx.tarefas().executar(trabalho, sucesso, erro -> Alertas.tratar(janela(), erro, null));
    }

    /**
     * Executa uma gravação em segundo plano; {@code ValidacaoException} destaca os campos do formulário.
     *
     * @param formulario formulário a destacar (pode ser nulo)
     * @param trabalho   gravação no banco
     * @param sucesso    recebe o resultado na thread da interface
     * @param <T>        tipo do resultado
     */
    protected <T> void gravar(ValidacaoFormulario formulario, Callable<T> trabalho, Consumer<T> sucesso) {
        if (formulario != null) {
            formulario.limpar();
        }
        ctx.tarefas().executar(trabalho, sucesso, erro -> Alertas.tratar(janela(), erro, formulario));
    }

    /**
     * Pede confirmação e, se o usuário aceitar, executa uma exclusão em segundo plano.
     *
     * @param titulo   título do alerta (ex.: "Excluir obra")
     * @param mensagem pergunta ao usuário
     * @param exclusao exclusão no banco
     * @param depois   executado na thread da interface após excluir
     */
    protected void excluirComConfirmacao(String titulo, String mensagem, Runnable exclusao, Runnable depois) {
        if (Alertas.confirmar(janela(), titulo, mensagem, "Excluir")) {
            ctx.tarefas().executar(() -> {
                exclusao.run();
                return Boolean.TRUE;
            }, ok -> depois.run(), erro -> Alertas.tratar(janela(), erro, null));
        }
    }
}
