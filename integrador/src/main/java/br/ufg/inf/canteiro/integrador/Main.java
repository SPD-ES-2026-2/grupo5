package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CountDownLatch;

/**
 * Ponto de entrada do integrador ({@code mvn -pl integrador exec:java}).
 *
 * <p>Lê o endereço do Redis da propriedade {@code canteiro.redis.url} (padrão {@value CanalRedis#URL_PADRAO}),
 * assina o canal e fica no ar até o processo ser interrompido (Ctrl+C).</p>
 */
public final class Main {

    private static final Logger LOG = LoggerFactory.getLogger(Main.class);

    private Main() {
    }

    /**
     * Inicia o integrador.
     *
     * @param args não utilizados
     * @throws InterruptedException se a espera pelo encerramento for interrompida
     */
    public static void main(String[] args) throws InterruptedException {
        String url = System.getProperty("canteiro.redis.url", CanalRedis.URL_PADRAO);
        CountDownLatch encerrar = new CountDownLatch(1);
        RedisListenerServer servidor = new RedisListenerServer(url, new RegistradorEventos());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            servidor.close();
            encerrar.countDown();
        }, "encerramento-integrador"));
        try {
            servidor.iniciar();
        } catch (RuntimeException e) {
            LOG.error("Não foi possível conectar ao Redis em {}: {}. Suba-o com 'docker compose up -d'.",
                    url, e.getMessage());
            servidor.close();
            System.exit(1);
        }
        encerrar.await();
    }
}
