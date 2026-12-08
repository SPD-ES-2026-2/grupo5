package br.ufg.inf.canteiro.integrador;

import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fila de reprocessamento e idempotência com Redis real (Testcontainers). Roda só com
 * {@code mvn -Pintegracao verify}.
 */
@Tag("integracao")
class FilaReprocessamentoRedisIntegracaoTest {

    private static GenericContainer<?> redisContainer;
    private static RedisClient cliente;
    private static StatefulRedisConnection<String, String> conexao;
    private RedisCommands<String, String> redis;

    @BeforeAll
    static void subir() {
        redisContainer = new GenericContainer<>(DockerImageName.parse("redis:7-alpine")).withExposedPorts(6379);
        redisContainer.start();
        cliente = RedisClient.create("redis://" + redisContainer.getHost() + ":" + redisContainer.getMappedPort(6379));
        conexao = cliente.connect();
    }

    @AfterAll
    static void derrubar() {
        conexao.close();
        cliente.shutdown();
        redisContainer.stop();
    }

    @BeforeEach
    void limpar() {
        redis = conexao.sync();
        redis.flushall();
    }

    @Test
    @DisplayName("retira só os itens vencidos, em ordem, e cada um uma vez")
    void deveRetirarVencidosEmOrdemQuandoHoraChega() {
        FilaReprocessamentoRedis fila = new FilaReprocessamentoRedis(redis);
        Instant agora = Instant.parse("2026-12-08T13:00:00Z");
        fila.agendar(new ItemReprocessamento("b", 2, "e2"), agora.minusSeconds(1));
        fila.agendar(new ItemReprocessamento("a", 1, "e1"), agora.minusSeconds(5));
        fila.agendar(new ItemReprocessamento("c", 1, "e3"), agora.plusSeconds(60));

        assertThat(fila.retirarVencidos(agora, 10)).extracting(ItemReprocessamento::mensagem)
                .containsExactly("a", "b");
        assertThat(fila.retirarVencidos(agora, 10)).isEmpty();
        assertThat(fila.pendentes()).isEqualTo(1);
    }

    @Test
    @DisplayName("guarda mensagens mortas e as devolve para o reprocessamento com falhas zeradas")
    void deveReenviarMortasQuandoSolicitado() {
        FilaReprocessamentoRedis fila = new FilaReprocessamentoRedis(redis);
        Instant agora = Instant.parse("2026-12-08T13:00:00Z");
        fila.registrarMorta(new MensagemMorta("x", 6, "esgotou", agora));
        fila.registrarMorta(new MensagemMorta("y", 1, "definitiva", agora));

        assertThat(fila.listarMortas()).extracting(MensagemMorta::mensagem).containsExactly("y", "x");
        assertThat(fila.reenviarMortas(agora)).isEqualTo(2);
        assertThat(fila.listarMortas()).isEmpty();
        assertThat(fila.retirarVencidos(agora, 10)).extracting(ItemReprocessamento::falhas).containsOnly(0);
    }

    @Test
    @DisplayName("o registro de idempotência aceita cada eventId uma vez e expira em 7 dias")
    void deveMarcarUmaVezQuandoEventoRepetido() {
        RegistroIdempotenciaRedis registro = new RegistroIdempotenciaRedis(redis);

        assertThat(registro.marcarSeNovo("e-1")).isTrue();
        assertThat(registro.marcarSeNovo("e-1")).isFalse();
        assertThat(registro.marcarSeNovo("e-2")).isTrue();
        assertThat(redis.ttl("canteiro:sync:evt:e-1")).isBetween(604_000L, 604_800L);
    }
}
