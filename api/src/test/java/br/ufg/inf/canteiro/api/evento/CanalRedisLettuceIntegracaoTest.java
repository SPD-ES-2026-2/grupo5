package br.ufg.inf.canteiro.api.evento;

import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import io.lettuce.core.RedisClient;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Clock;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@link CanalRedisLettuce} com Redis real (Testcontainers). Roda só com {@code mvn -Pintegracao verify}.
 */
@Tag("integracao")
class CanalRedisLettuceIntegracaoTest {

    @Test
    @DisplayName("publicar sem nenhum assinante é falha; com o integrador assinando, publica")
    void deveFalharSemAssinanteEPublicarComAssinante() {
        try (GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
                .withExposedPorts(6379)) {
            redis.start();
            String url = "redis://" + redis.getHost() + ":" + redis.getMappedPort(6379);
            CanalRedisLettuce canal = new CanalRedisLettuce(url, Duration.ofSeconds(2), Duration.ofSeconds(1),
                    Clock.systemUTC());
            RedisClient assinante = RedisClient.create(url);
            try {
                assertThatThrownBy(() -> canal.publicar(CanalRedis.CRUD, "{}"))
                        .isInstanceOf(SemAssinantesException.class).hasMessageContaining(CanalRedis.CRUD);

                StatefulRedisPubSubConnection<String, String> conexao = assinante.connectPubSub();
                conexao.sync().subscribe(CanalRedis.CRUD);

                assertThatCode(() -> canal.publicar(CanalRedis.CRUD, "{}")).doesNotThrowAnyException();
                conexao.close();
            } finally {
                assinante.shutdown();
                canal.destroy();
            }
        }
    }
}
