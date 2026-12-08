package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import io.lettuce.core.Limit;
import io.lettuce.core.Range;
import io.lettuce.core.ScoredValue;
import io.lettuce.core.api.sync.RedisCommands;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Fila de reprocessamento no próprio Redis, que sobrevive a uma queda do integrador.
 *
 * <ul>
 *   <li>{@value CanalRedis#FILA_REPROCESSAMENTO}: <i>sorted set</i> cuja nota é o instante (em milissegundos) da
 *       próxima tentativa; assim o integrador pega só o que já venceu, na ordem;</li>
 *   <li>{@value CanalRedis#FILA_MENSAGENS_MORTAS}: lista com as mensagens mortas (a mais nova primeiro).</li>
 * </ul>
 */
public class FilaReprocessamentoRedis implements FilaReprocessamento {

    private final RedisCommands<String, String> redis;

    /**
     * Cria a fila sobre uma conexão já aberta.
     *
     * @param redis comandos síncronos do Lettuce
     */
    public FilaReprocessamentoRedis(RedisCommands<String, String> redis) {
        this.redis = Objects.requireNonNull(redis, "redis");
    }

    @Override
    public void agendar(ItemReprocessamento item, Instant quando) {
        redis.zadd(CanalRedis.FILA_REPROCESSAMENTO, quando.toEpochMilli(), item.paraJson());
    }

    @Override
    public List<ItemReprocessamento> retirarVencidos(Instant agora, int limite) {
        List<ScoredValue<String>> vencidos = redis.zrangebyscoreWithScores(CanalRedis.FILA_REPROCESSAMENTO,
                Range.create(Double.NEGATIVE_INFINITY, (double) agora.toEpochMilli()), Limit.create(0, limite));
        List<ItemReprocessamento> retirados = new ArrayList<>();
        for (ScoredValue<String> vencido : vencidos) {
            // ZREM devolve 1 só para quem removeu: o item nunca é processado duas vezes
            if (redis.zrem(CanalRedis.FILA_REPROCESSAMENTO, vencido.getValue()) == 1) {
                retirados.add(ItemReprocessamento.deJson(vencido.getValue()));
            }
        }
        return retirados;
    }

    @Override
    public long pendentes() {
        return redis.zcard(CanalRedis.FILA_REPROCESSAMENTO);
    }

    @Override
    public void registrarMorta(MensagemMorta mensagem) {
        redis.lpush(CanalRedis.FILA_MENSAGENS_MORTAS, mensagem.paraJson());
    }

    @Override
    public List<MensagemMorta> listarMortas() {
        return redis.lrange(CanalRedis.FILA_MENSAGENS_MORTAS, 0, -1).stream().map(MensagemMorta::deJson).toList();
    }

    @Override
    public int reenviarMortas(Instant agora) {
        int reenviadas = 0;
        String json;
        while ((json = redis.rpop(CanalRedis.FILA_MENSAGENS_MORTAS)) != null) {
            MensagemMorta morta = MensagemMorta.deJson(json);
            agendar(new ItemReprocessamento(morta.mensagem(), 0, morta.erro()), agora);
            reenviadas++;
        }
        return reenviadas;
    }
}
