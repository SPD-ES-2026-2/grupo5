package br.ufg.inf.canteiro.desktop.sync;

import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import io.lettuce.core.ClientOptions;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.SocketOptions;
import io.lettuce.core.TimeoutOptions;
import io.lettuce.core.api.StatefulRedisConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * {@link PublicadorRedis} com Lettuce. A conexão é criada só no primeiro uso, reutilizada entre as rodadas e
 * recriada depois de uma falha. Tempos curtos (2 s) e sem reconexão automática: com o Redis fora, a chamada falha
 * logo e o evento continua pendente no outbox, em vez de ficar retido num buffer do cliente.
 *
 * <p>Endereço: propriedade de sistema {@value #PROPRIEDADE_URL} (padrão {@link CanalRedis#URL_PADRAO}).</p>
 */
public class PublicadorRedisLettuce implements PublicadorRedis {

    /** Propriedade de sistema com a URL do Redis. */
    public static final String PROPRIEDADE_URL = "canteiro.redis.url";

    private static final Logger LOG = LoggerFactory.getLogger(PublicadorRedisLettuce.class);
    private static final Duration TEMPO_LIMITE = Duration.ofSeconds(2);

    private final String url;
    private RedisClient cliente;
    private StatefulRedisConnection<String, String> conexao;

    /**
     * Cria o publicador com a URL configurada ({@value #PROPRIEDADE_URL} ou o padrão).
     */
    public PublicadorRedisLettuce() {
        this(urlConfigurada());
    }

    /**
     * Cria o publicador para uma URL específica. Nenhuma conexão é aberta aqui.
     *
     * @param url URL do Redis (ex.: {@code redis://localhost:6379})
     */
    public PublicadorRedisLettuce(String url) {
        this.url = url;
    }

    /**
     * URL do Redis definida pela propriedade {@value #PROPRIEDADE_URL} ou {@link CanalRedis#URL_PADRAO}.
     *
     * @return URL do Redis
     */
    public static String urlConfigurada() {
        String valor = System.getProperty(PROPRIEDADE_URL);
        return valor == null || valor.isBlank() ? CanalRedis.URL_PADRAO : valor.strip();
    }

    /**
     * URL do Redis usada por este publicador.
     *
     * @return URL
     */
    public String getUrl() {
        return url;
    }

    @Override
    public synchronized long publicar(String canal, String mensagem) {
        try {
            return conexao().sync().publish(canal, mensagem);
        } catch (RuntimeException e) {
            descartarConexao();
            throw new RedisIndisponivelException("Falha ao publicar no Redis " + url + ": " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized long assinantes(String canal) {
        try {
            Long quantidade = conexao().sync().pubsubNumsub(canal).get(canal);
            return quantidade == null ? 0 : quantidade;
        } catch (RuntimeException e) {
            descartarConexao();
            throw new RedisIndisponivelException("Falha ao consultar o Redis " + url + ": " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized boolean disponivel() {
        try {
            return "PONG".equalsIgnoreCase(conexao().sync().ping());
        } catch (RuntimeException e) {
            LOG.debug("Redis {} não respondeu ao PING: {}", url, e.getMessage());
            descartarConexao();
            return false;
        }
    }

    @Override
    public synchronized void close() {
        descartarConexao();
        if (cliente != null) {
            cliente.shutdown(0, 2, TimeUnit.SECONDS);
            cliente = null;
        }
    }

    private StatefulRedisConnection<String, String> conexao() {
        if (conexao == null || !conexao.isOpen()) {
            if (cliente == null) {
                RedisURI uri = RedisURI.create(url);
                uri.setTimeout(TEMPO_LIMITE);
                cliente = RedisClient.create(uri);
                cliente.setOptions(ClientOptions.builder()
                        .autoReconnect(false)
                        .disconnectedBehavior(ClientOptions.DisconnectedBehavior.REJECT_COMMANDS)
                        .socketOptions(SocketOptions.builder().connectTimeout(TEMPO_LIMITE).build())
                        .timeoutOptions(TimeoutOptions.enabled(TEMPO_LIMITE))
                        .build());
            }
            conexao = cliente.connect();
            LOG.info("Conectado ao Redis {}", url);
        }
        return conexao;
    }

    private void descartarConexao() {
        if (conexao != null) {
            try {
                conexao.close();
            } catch (RuntimeException e) {
                LOG.debug("Falha ao fechar a conexão com o Redis", e);
            }
            conexao = null;
        }
    }
}
