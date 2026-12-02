package br.ufg.inf.canteiro.api.evento;

import br.ufg.inf.canteiro.api.Exemplos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CanalRedisLettuceTest {

    private final CanalRedisLettuce canal = new CanalRedisLettuce("redis://127.0.0.1:1", Duration.ofMillis(500),
            Duration.ofSeconds(10), Exemplos.RELOGIO);

    @AfterEach
    void fechar() {
        canal.destroy();
    }

    @Test
    @DisplayName("publicar: Redis inacessível lança exceção e, durante a espera, nem tenta reconectar")
    void deveFalharRapidoQuandoRedisInacessivel() {
        assertThatThrownBy(() -> canal.publicar("crud-channel", "{}")).isInstanceOf(RuntimeException.class);

        assertThatThrownBy(() -> canal.publicar("crud-channel", "{}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("nova tentativa");
    }
}
