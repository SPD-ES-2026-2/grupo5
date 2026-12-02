package br.ufg.inf.canteiro.desktop;

import javafx.application.Application;

/**
 * Ponto de entrada da aplicação. Uma classe que não estende {@link Application} permite iniciar o JavaFX pelo
 * classpath (sem {@code module-info}), inclusive num jar executável.
 */
public final class Launcher {

    private Launcher() {
    }

    /**
     * Inicia a aplicação JavaFX.
     *
     * @param args argumentos da linha de comando (repassados ao JavaFX)
     */
    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}
