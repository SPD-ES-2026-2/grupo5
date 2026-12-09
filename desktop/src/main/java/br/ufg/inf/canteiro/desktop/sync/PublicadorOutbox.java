package br.ufg.inf.canteiro.desktop.sync;

import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import br.ufg.inf.canteiro.orm.modelo.RegistroOutbox;
import br.ufg.inf.canteiro.orm.outbox.RepositorioOutbox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Publica no Redis os eventos gravados no outbox do SQLite (padrão <i>Transactional Outbox</i>).
 *
 * <p>A cada rodada (por padrão a cada {@value #INTERVALO_PADRAO_SEGUNDOS} s, numa thread daemon própria) lê até
 * {@value #LIMITE_POR_RODADA} registros pendentes em ordem de criação, publica o {@code payload} de cada um no canal
 * {@link CanalRedis#CRUD} e marca o registro como publicado. Se o Redis falhar, registra um aviso, incrementa as
 * tentativas do registro, mantém-no pendente e encerra a rodada (a ordem dos eventos é preservada). A interface
 * nunca espera pelo Redis: ela só consulta {@link #status()}.</p>
 *
 * <p>O Pub/Sub do Redis não guarda mensagens: um {@code PUBLISH} sem assinantes (resposta {@code 0}) se perde.
 * Por isso, quando ninguém escuta o canal (integrador fora do ar), o evento é tratado como não entregue: fica
 * pendente no outbox, a rodada é encerrada e a barra de status mostra "Integrador offline". Quando o integrador
 * volta, a rodada seguinte entrega tudo, em ordem.</p>
 */
public class PublicadorOutbox implements AutoCloseable {

    /** Máximo de eventos publicados por rodada. */
    public static final int LIMITE_POR_RODADA = 100;
    /** Intervalo padrão entre rodadas, em segundos. */
    public static final long INTERVALO_PADRAO_SEGUNDOS = 10;

    private static final Logger LOG = LoggerFactory.getLogger(PublicadorOutbox.class);

    private final RepositorioOutbox outbox;
    private final PublicadorRedis redis;
    private final Clock relogio;
    private ScheduledExecutorService agendador;

    private volatile boolean redisOnline;
    private volatile boolean integradorOnline;
    private volatile Instant ultimaRodada;
    private volatile int publicadosNaUltimaRodada;

    /**
     * Cria o publicador (ainda parado; ver {@link #iniciar()}).
     *
     * @param outbox  repositório do outbox
     * @param redis   cliente Redis (Lettuce ou fake)
     * @param relogio relógio para registrar o instante das rodadas
     */
    public PublicadorOutbox(RepositorioOutbox outbox, PublicadorRedis redis, Clock relogio) {
        this.outbox = Objects.requireNonNull(outbox, "outbox");
        this.redis = Objects.requireNonNull(redis, "redis");
        this.relogio = Objects.requireNonNull(relogio, "relogio");
    }

    /**
     * Inicia as rodadas periódicas com o intervalo padrão; a primeira ocorre logo após o início.
     */
    public void iniciar() {
        iniciar(Duration.ofSeconds(INTERVALO_PADRAO_SEGUNDOS));
    }

    /**
     * Inicia as rodadas periódicas.
     *
     * @param intervalo intervalo entre o fim de uma rodada e o início da próxima
     * @throws IllegalStateException se já estiver iniciado
     */
    public synchronized void iniciar(Duration intervalo) {
        if (agendador != null) {
            throw new IllegalStateException("O publicador do outbox já foi iniciado");
        }
        agendador = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "canteiro-publicador-outbox");
            thread.setDaemon(true);
            return thread;
        });
        agendador.scheduleWithFixedDelay(this::rodadaSegura, 1000, intervalo.toMillis(), TimeUnit.MILLISECONDS);
        LOG.info("Publicador do outbox iniciado (a cada {} s, canal {})", intervalo.toSeconds(), CanalRedis.CRUD);
    }

    /**
     * Executa uma rodada de publicação imediatamente, na thread de quem chama.
     *
     * @return quantidade de eventos publicados nesta rodada
     */
    public synchronized int publicarPendentes() {
        List<RegistroOutbox> pendentes = outbox.listarPendentes(LIMITE_POR_RODADA);
        int publicados = 0;
        boolean online;
        boolean integrador;
        if (pendentes.isEmpty()) {
            online = redis.disponivel();
            integrador = online && haAssinantes();
        } else {
            online = true;
            integrador = true;
            for (RegistroOutbox registro : pendentes) {
                long receptores;
                try {
                    receptores = redis.publicar(CanalRedis.CRUD, registro.getPayload());
                } catch (RuntimeException e) {
                    LOG.warn("Redis indisponível; {} evento(s) continuam pendentes no outbox ({})",
                            pendentes.size() - publicados, e.getMessage());
                    outbox.incrementarTentativas(registro.getId());
                    online = false;
                    integrador = false;
                    break;
                }
                if (receptores == 0) {
                    // ninguém escutava o canal: a mensagem se perdeu no Redis, então o evento continua pendente
                    LOG.warn("Nenhum assinante em {} (integrador fora do ar?); {} evento(s) continuam pendentes",
                            CanalRedis.CRUD, pendentes.size() - publicados);
                    outbox.incrementarTentativas(registro.getId());
                    integrador = false;
                    break;
                }
                outbox.marcarPublicado(registro.getId());
                publicados++;
            }
            if (publicados > 0) {
                LOG.info("{} evento(s) do outbox publicados em {}", publicados, CanalRedis.CRUD);
            }
        }
        redisOnline = online;
        integradorOnline = integrador;
        ultimaRodada = relogio.instant();
        publicadosNaUltimaRodada = publicados;
        return publicados;
    }

    /**
     * Quantidade de eventos ainda não publicados (consulta o banco).
     *
     * @return eventos pendentes no outbox
     */
    public long contarPendentes() {
        return outbox.contarPendentes();
    }

    /**
     * Indica se o Redis respondeu na última rodada.
     *
     * @return {@code true} se online
     */
    public boolean isRedisOnline() {
        return redisOnline;
    }

    /**
     * Indica se o integrador escutava o canal na última rodada.
     *
     * @return {@code true} se havia ao menos um assinante
     */
    public boolean isIntegradorOnline() {
        return integradorOnline;
    }

    /**
     * Situação atual para a barra de status (consulta a quantidade de pendentes no banco).
     *
     * @return situação da sincronização
     */
    public StatusSincronizacao status() {
        return new StatusSincronizacao(contarPendentes(), redisOnline, integradorOnline, ultimaRodada,
                publicadosNaUltimaRodada);
    }

    /**
     * Para as rodadas (aguardando a rodada em andamento por até 3 s) e fecha o cliente Redis.
     */
    @Override
    public void close() {
        ScheduledExecutorService atual;
        synchronized (this) {
            atual = agendador;
            agendador = null;
        }
        if (atual != null) {
            atual.shutdown();
            try {
                if (!atual.awaitTermination(3, TimeUnit.SECONDS)) {
                    atual.shutdownNow();
                }
            } catch (InterruptedException e) {
                atual.shutdownNow();
                Thread.currentThread().interrupt();
            }
            LOG.info("Publicador do outbox parado");
        }
        redis.close();
    }

    private boolean haAssinantes() {
        try {
            return redis.assinantes(CanalRedis.CRUD) > 0;
        } catch (RuntimeException e) {
            LOG.debug("Não foi possível contar os assinantes de {}: {}", CanalRedis.CRUD, e.getMessage());
            return false;
        }
    }

    private void rodadaSegura() {
        try {
            publicarPendentes();
        } catch (RuntimeException e) {
            // uma falha (ex.: banco ocupado) não pode cancelar as próximas rodadas agendadas
            LOG.error("Falha na rodada do publicador do outbox", e);
        }
    }
}
