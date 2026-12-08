package br.ufg.inf.canteiro.api.evento;

import io.lettuce.core.ClientOptions;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.SocketOptions;
import io.lettuce.core.api.StatefulRedisConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * {@link CanalPublicacao} sobre Redis Pub/Sub com o cliente Lettuce (como no tutorial da disciplina).
 *
 * <p>A conexão é aberta <em>preguiçosamente</em> na primeira publicação e reaproveitada nas seguintes, de modo
 * que a API sobe mesmo com o Redis fora do ar. Comandos com a conexão caída são rejeitados na hora
 * ({@code REJECT_COMMANDS}) em vez de ficarem enfileirados, e depois de uma falha de conexão o canal espera
 * {@code canteiro.redis.espera-apos-falha} antes de tentar conectar de novo, para não atrasar cada requisição
 * HTTP enquanto o Redis estiver indisponível.</p>
 */
@Component
public class CanalRedisLettuce implements CanalPublicacao, DisposableBean {

    private static final Logger LOG = LoggerFactory.getLogger(CanalRedisLettuce.class);

    private final RedisClient cliente;
    private final Clock relogio;
    private final Duration esperaAposFalha;
    private final String url;

    private StatefulRedisConnection<String, String> conexao;
    private Instant proximaTentativa = Instant.MIN;

    /**
     * Cria o canal sem conectar.
     *
     * @param url             endereço do Redis ({@code canteiro.redis.url})
     * @param tempoLimite     tempo máximo para conectar e para cada comando ({@code canteiro.redis.tempo-limite})
     * @param esperaAposFalha intervalo sem novas tentativas de conexão após uma falha
     * @param relogio         relógio da aplicação
     */
    public CanalRedisLettuce(@Value("${canteiro.redis.url:redis://localhost:6379}") String url,
                             @Value("${canteiro.redis.tempo-limite:2s}") Duration tempoLimite,
                             @Value("${canteiro.redis.espera-apos-falha:10s}") Duration esperaAposFalha,
                             Clock relogio) {
        RedisURI uri = RedisURI.create(url);
        uri.setTimeout(tempoLimite);
        this.cliente = RedisClient.create(uri);
        this.cliente.setOptions(ClientOptions.builder()
                .disconnectedBehavior(ClientOptions.DisconnectedBehavior.REJECT_COMMANDS)
                .socketOptions(SocketOptions.builder().connectTimeout(tempoLimite).build())
                .build());
        this.relogio = relogio;
        this.esperaAposFalha = esperaAposFalha;
        this.url = url;
    }

    /**
     * Publica a mensagem no canal, conectando ao Redis se ainda não houver conexão.
     *
     * @param canal    nome do canal
     * @param mensagem texto a publicar
     * @throws SemAssinantesException se ninguém assinar o canal (o integrador perderia o evento)
     * @throws RuntimeException        se não for possível conectar ou publicar
     */
    @Override
    public void publicar(String canal, String mensagem) {
        if (conexao().sync().publish(canal, mensagem) == 0) {
            throw new SemAssinantesException(canal);
        }
    }

    private synchronized StatefulRedisConnection<String, String> conexao() {
        if (conexao != null && conexao.isOpen()) {
            return conexao;
        }
        Instant agora = relogio.instant();
        if (agora.isBefore(proximaTentativa)) {
            throw new IllegalStateException("Redis indisponível em " + url
                    + "; nova tentativa de conexão a partir de " + proximaTentativa);
        }
        try {
            conexao = cliente.connect();
            LOG.info("Conectado ao Redis em {}", url);
            return conexao;
        } catch (RuntimeException e) {
            proximaTentativa = agora.plus(esperaAposFalha);
            throw e;
        }
    }

    /**
     * Fecha a conexão e libera os recursos do cliente Lettuce ao encerrar a aplicação.
     */
    @Override
    public synchronized void destroy() {
        if (conexao != null) {
            conexao.close();
        }
        cliente.shutdown();
    }
}
