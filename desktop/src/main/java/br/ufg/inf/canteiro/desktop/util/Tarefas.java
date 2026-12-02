package br.ufg.inf.canteiro.desktop.util;

import javafx.concurrent.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Executa o acesso ao banco fora da <i>JavaFX Application Thread</i> usando {@link Task}. Os callbacks de sucesso
 * e de falha rodam de volta na thread da interface.
 *
 * <p>Uma única thread de fundo (daemon) atende todas as telas: as operações ficam em ordem (salvar e depois
 * recarregar a lista) e o SQLite não recebe escritas concorrentes da própria interface.</p>
 */
public class Tarefas implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(Tarefas.class);

    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "canteiro-banco");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * Executa um trabalho em segundo plano.
     *
     * @param trabalho trabalho a executar fora da thread da interface
     * @param sucesso  chamado na thread da interface com o resultado
     * @param falha    chamado na thread da interface com a exceção
     * @param <T>      tipo do resultado
     * @return a {@link Task} submetida
     */
    public <T> Task<T> executar(Callable<T> trabalho, Consumer<T> sucesso, Consumer<Throwable> falha) {
        Task<T> tarefa = new Task<>() {
            @Override
            protected T call() throws Exception {
                return trabalho.call();
            }
        };
        tarefa.setOnSucceeded(e -> sucesso.accept(tarefa.getValue()));
        tarefa.setOnFailed(e -> {
            Throwable erro = tarefa.getException();
            LOG.debug("Tarefa em segundo plano falhou", erro);
            falha.accept(erro);
        });
        executor.submit(tarefa);
        return tarefa;
    }

    /**
     * Encerra a thread de fundo, aguardando até 3 s pelas tarefas em andamento.
     */
    @Override
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(3, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
