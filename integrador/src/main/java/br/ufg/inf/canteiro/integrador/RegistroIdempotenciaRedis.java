package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import io.lettuce.core.SetArgs;
import io.lettuce.core.api.sync.RedisCommands;

import java.util.Objects;

/**
 * Registro de idempotência no Redis: {@code SET canteiro:sync:evt:{eventId} 1 NX EX 604800}. A chave expira em
 * 7 dias, tempo de sobra para qualquer reenvio do outbox.
 */
public class RegistroIdempotenciaRedis implements RegistroIdempotencia {

    private static final SetArgs SO_SE_NOVO = SetArgs.Builder.nx().ex(CanalRedis.TTL_EVENTO_PROCESSADO_SEGUNDOS);

    private final RedisCommands<String, String> redis;

    /**
     * Cria o registro sobre uma conexão já aberta.
     *
     * @param redis comandos síncronos do Lettuce
     */
    public RegistroIdempotenciaRedis(RedisCommands<String, String> redis) {
        this.redis = Objects.requireNonNull(redis, "redis");
    }

    @Override
    public boolean marcarSeNovo(String eventId) {
        // SET ... NX devolve "OK" quando grava e null quando a chave já existe
        return "OK".equals(redis.set(CanalRedis.chaveEventoProcessado(eventId), "1", SO_SE_NOVO));
    }
}
