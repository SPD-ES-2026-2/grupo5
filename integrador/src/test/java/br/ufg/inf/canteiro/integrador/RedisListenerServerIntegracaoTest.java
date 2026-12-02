package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Teste com Redis real (Testcontainers). Roda só com {@code mvn -Pintegracao verify}.
 */
@Tag("integracao")
class RedisListenerServerIntegracaoTest {

    @Test
    @DisplayName("recebe o evento publicado no crud-channel")
    void deveReceberEventoQuandoPublicadoNoCanal() throws Exception {
        try (GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
                .withExposedPorts(6379)) {
            redis.start();
            String url = "redis://" + redis.getHost() + ":" + redis.getMappedPort(6379);
            List<String> recebidas = new CopyOnWriteArrayList<>();
            String json = EventoSincronizacao.criar(TipoOperacao.CREATE, Origem.BD2,
                    RegistradorEventosTest.obra(), Instant.now()).paraJson();

            try (RedisListenerServer servidor = new RedisListenerServer(url, (canal, msg) -> recebidas.add(msg))) {
                servidor.iniciar();
                RedisClient publicador = RedisClient.create(url);
                try (StatefulRedisConnection<String, String> conexao = publicador.connect()) {
                    conexao.sync().publish(CanalRedis.CRUD, json);
                }
                publicador.shutdown();
                long limite = System.nanoTime() + Duration.ofSeconds(5).toNanos();
                while (recebidas.isEmpty() && System.nanoTime() < limite) {
                    Thread.sleep(50);
                }
            }

            assertThat(recebidas).containsExactly(json);
        }
    }
}
