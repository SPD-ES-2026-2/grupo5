package br.ufg.inf.canteiro.desktop;

import br.ufg.inf.canteiro.desktop.util.Alertas;
import br.ufg.inf.canteiro.desktop.util.Formatadores;
import br.ufg.inf.canteiro.desktop.util.Navegacao;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;

/**
 * Aplicação JavaFX do canteiro. Em {@link #init()} abre o banco SQLite e monta o {@link Contexto}; em
 * {@link #start(Stage)} exibe a {@code MainView} e inicia o publicador do outbox (que tolera o Redis fora do ar);
 * em {@link #stop()} para o publicador e fecha o banco.
 */
public class App extends Application {

    private static final Logger LOG = LoggerFactory.getLogger(App.class);

    private Contexto contexto;
    private Throwable falhaAoIniciar;

    /**
     * Cria a aplicação (chamado pelo JavaFX).
     */
    public App() {
        // construtor público exigido pelo Application.launch
    }

    /**
     * Define o locale brasileiro e abre o banco (fora da thread da interface).
     */
    @Override
    public void init() {
        Locale.setDefault(Formatadores.PT_BR);
        try {
            contexto = Contexto.padrao();
        } catch (RuntimeException e) {
            LOG.error("Não foi possível abrir o banco local", e);
            falhaAoIniciar = e;
        }
    }

    /**
     * Monta a janela principal e inicia a sincronização.
     *
     * @param palco janela principal
     */
    @Override
    public void start(Stage palco) {
        if (falhaAoIniciar != null) {
            Alertas.erro(null, "Canteiro", "Não foi possível abrir o banco de dados local.", falhaAoIniciar);
            Platform.exit();
            return;
        }
        Parent raiz = contexto.navegacao().carregarRaiz(Navegacao.VIEW_PRINCIPAL);
        Scene cena = new Scene(raiz, 1280, 800);
        cena.getStylesheets().add(Navegacao.CSS);
        palco.setTitle("Canteiro — Diário de Obra");
        palco.setMinWidth(1080);
        palco.setMinHeight(680);
        palco.setScene(cena);
        palco.show();
        contexto.publicador().iniciar();
        LOG.info("Canteiro iniciado (banco {})", contexto.urlBanco());
    }

    /**
     * Para o publicador do outbox e fecha o banco.
     */
    @Override
    public void stop() {
        if (contexto != null) {
            contexto.close();
        }
        LOG.info("Canteiro encerrado");
    }
}
