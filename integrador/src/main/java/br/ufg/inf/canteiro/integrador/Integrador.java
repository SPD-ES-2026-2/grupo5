package br.ufg.inf.canteiro.integrador;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Executa o {@link ProcessadorSincronizacao} numa thread própria, fora da thread de rede do Lettuce.
 *
 * <p>Uma única thread recebe tanto as mensagens do canal quanto os reprocessamentos vencidos: assim os eventos são
 * aplicados na ordem em que chegaram, nenhum aplicador é chamado por duas threads ao mesmo tempo e uma gravação
 * lenta não atrasa a recepção das mensagens seguintes (que esperam na fila da thread).</p>
 */
public class Integrador implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(Integrador.class);

    /** Quantidade máxima de itens retirados da fila de reprocessamento por rodada. */
    public static final int LIMITE_REPROCESSAMENTO_POR_RODADA = 50;

    private final ProcessadorSincronizacao processador;
    private final FilaReprocessamento fila;
    private final EstatisticasIntegrador estatisticas;
    private final Clock relogio;
    private final ScheduledExecutorService executor;
    private String ultimoResumo = "";

    /**
     * Cria o integrador sem iniciar as tarefas periódicas.
     *
     * @param processador  processador de eventos
     * @param fila         fila de reprocessamento
     * @param estatisticas contadores (para o log periódico)
     * @param relogio      relógio (UTC)
     */
    public Integrador(ProcessadorSincronizacao processador, FilaReprocessamento fila,
                      EstatisticasIntegrador estatisticas, Clock relogio) {
        this.processador = Objects.requireNonNull(processador, "processador");
        this.fila = Objects.requireNonNull(fila, "fila");
        this.estatisticas = Objects.requireNonNull(estatisticas, "estatisticas");
        this.relogio = Objects.requireNonNull(relogio, "relogio");
        this.executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "integrador-sincronizacao");
            t.setDaemon(true);
            return t;
        });
    }

    /**
     * Receptor para o {@link RedisListenerServer}: só enfileira a mensagem e devolve na hora.
     *
     * @return processador que entrega cada mensagem à thread do integrador
     */
    public ProcessadorEventos receptor() {
        return (canal, mensagem) -> executor.execute(() -> protegido(() -> processador.processar(canal, mensagem)));
    }

    /**
     * Inicia a verificação periódica da fila de reprocessamento e o resumo periódico no log.
     *
     * @param intervaloReprocessamento de quanto em quanto tempo procurar eventos vencidos
     * @param intervaloResumo          de quanto em quanto tempo registrar os contadores (só se mudaram)
     */
    public void iniciar(Duration intervaloReprocessamento, Duration intervaloResumo) {
        executor.scheduleWithFixedDelay(() -> protegido(this::reprocessarVencidos),
                intervaloReprocessamento.toMillis(), intervaloReprocessamento.toMillis(), TimeUnit.MILLISECONDS);
        executor.scheduleWithFixedDelay(() -> protegido(this::registrarResumo),
                intervaloResumo.toMillis(), intervaloResumo.toMillis(), TimeUnit.MILLISECONDS);
    }

    /**
     * Reprocessa os eventos cuja hora de nova tentativa já chegou, na thread de quem chama.
     *
     * @return quantidade de eventos reprocessados
     */
    public int reprocessarVencidos() {
        List<ItemReprocessamento> vencidos;
        try {
            vencidos = fila.retirarVencidos(relogio.instant(), LIMITE_REPROCESSAMENTO_POR_RODADA);
        } catch (RuntimeException e) {
            LOG.warn("Não foi possível consultar a fila de reprocessamento: {}", e.getMessage());
            return 0;
        }
        vencidos.forEach(processador::reprocessar);
        return vencidos.size();
    }

    /**
     * Espera a thread do integrador terminar tudo o que já foi enfileirado (usado em testes e no encerramento).
     *
     * @param limite tempo máximo de espera
     * @return {@code true} se a fila esvaziou dentro do limite
     */
    public boolean aguardarOcioso(Duration limite) {
        try {
            executor.submit(() -> { }).get(limite.toMillis(), TimeUnit.MILLISECONDS);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException | TimeoutException | java.util.concurrent.RejectedExecutionException e) {
            return false;
        }
    }

    /**
     * Termina os eventos já enfileirados (até 5 s) e para a thread.
     */
    @Override
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        LOG.info("Resumo final: {}", estatisticas.resumo());
    }

    private void registrarResumo() {
        String resumo = estatisticas.resumo();
        if (!resumo.equals(ultimoResumo)) {
            ultimoResumo = resumo;
            long pendentes;
            try {
                pendentes = fila.pendentes();
            } catch (RuntimeException e) {
                pendentes = -1;
            }
            LOG.info("Resumo: {}; aguardando reprocessamento={}", resumo, pendentes < 0 ? "?" : pendentes);
        }
    }

    private static void protegido(Runnable tarefa) {
        try {
            tarefa.run();
        } catch (RuntimeException e) {
            // uma exceção não pode matar a thread do integrador
            LOG.error("Erro inesperado no integrador", e);
        }
    }
}
