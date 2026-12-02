package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import io.lettuce.core.RedisClient;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * Assina o canal {@link CanalRedis#CRUD} no Redis (Lettuce, Pub/Sub) e entrega cada mensagem ao
 * {@link ProcessadorEventos}. Mesmo papel do {@code RedisListenerServer} do tutorial da disciplina.
 *
 * <p>O Lettuce reconecta sozinho se o Redis cair; ao reconectar, a assinatura é refeita automaticamente.</p>
 */
public class RedisListenerServer implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(RedisListenerServer.class);

    private final RedisClient cliente;
    private final ProcessadorEventos processador;
    private StatefulRedisPubSubConnection<String, String> conexao;

    /**
     * Cria o servidor sem conectar.
     *
     * @param urlRedis    endereço do Redis (ex.: {@code redis://localhost:6379})
     * @param processador quem trata cada mensagem recebida
     */
    public RedisListenerServer(String urlRedis, ProcessadorEventos processador) {
        this.cliente = RedisClient.create(Objects.requireNonNull(urlRedis, "urlRedis"));
        this.processador = Objects.requireNonNull(processador, "processador");
    }

    /**
     * Conecta ao Redis e assina o canal de sincronização.
     *
     * @throws io.lettuce.core.RedisConnectionException se o Redis estiver indisponível
     */
    public void iniciar() {
        conexao = cliente.connectPubSub();
        conexao.addListener(new RedisPubSubAdapter<>() {
            @Override
            public void message(String canal, String mensagem) {
                processador.processar(canal, mensagem);
            }
        });
        conexao.sync().subscribe(CanalRedis.CRUD);
        LOG.info("Integrador assinando o canal {}", CanalRedis.CRUD);
    }

    /**
     * Cancela a assinatura e libera as conexões.
     */
    @Override
    public void close() {
        if (conexao != null) {
            conexao.close();
        }
        cliente.shutdown();
        LOG.info("Integrador encerrado");
    }
}
