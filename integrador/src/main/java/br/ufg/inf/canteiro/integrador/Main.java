package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.sincronizacao.Aplicador;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.PrintStream;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;

/**
 * Ponto de entrada do integrador ({@code mvn -pl integrador exec:java}).
 *
 * <p>Comandos (em {@code -Dexec.args=...}):</p>
 * <ul>
 *   <li>sem argumento: assina o canal e sincroniza até o processo ser interrompido (Ctrl+C);</li>
 *   <li>{@value #CMD_LISTAR_MORTAS}: lista as mensagens mortas e sai;</li>
 *   <li>{@value #CMD_REPROCESSAR_MORTAS}: devolve as mensagens mortas para a fila de reprocessamento e sai
 *       (o integrador em execução as tenta de novo).</li>
 * </ul>
 *
 * <p>Configuração por propriedades do sistema ({@code -D...}): {@code canteiro.redis.url} (padrão
 * {@value CanalRedis#URL_PADRAO}) e as propriedades de cada aplicador instalado.</p>
 */
public final class Main {

    /** Comando que lista as mensagens mortas. */
    public static final String CMD_LISTAR_MORTAS = "mensagens-mortas";
    /** Comando que devolve as mensagens mortas para o reprocessamento. */
    public static final String CMD_REPROCESSAR_MORTAS = "reprocessar-mortas";

    private static final Logger LOG = LoggerFactory.getLogger(Main.class);
    private static final Duration INTERVALO_REPROCESSAMENTO = Duration.ofSeconds(1);
    private static final Duration INTERVALO_RESUMO = Duration.ofSeconds(60);
    private static final Duration TEMPO_LIMITE_COMANDO = Duration.ofSeconds(5);

    private Main() {
    }

    /**
     * Inicia o integrador ou executa um comando de manutenção.
     *
     * @param args comando opcional
     * @throws InterruptedException se a espera pelo encerramento for interrompida
     */
    public static void main(String[] args) throws InterruptedException {
        Properties propriedades = System.getProperties();
        String url = propriedades.getProperty("canteiro.redis.url", CanalRedis.URL_PADRAO);
        String comando = args.length > 0 ? args[0] : "";
        RedisClient cliente = RedisClient.create(url);
        cliente.setDefaultTimeout(TEMPO_LIMITE_COMANDO);
        StatefulRedisConnection<String, String> conexao;
        try {
            conexao = cliente.connect();
        } catch (RuntimeException e) {
            LOG.error("Não foi possível conectar ao Redis em {}: {}. Suba-o com 'docker compose up -d'.",
                    url, e.getMessage());
            cliente.shutdown();
            System.exit(1);
            return;
        }
        FilaReprocessamentoRedis fila = new FilaReprocessamentoRedis(conexao.sync());
        switch (comando) {
            case CMD_LISTAR_MORTAS -> listarMortas(fila, System.out);
            case CMD_REPROCESSAR_MORTAS -> System.out.println(fila.reenviarMortas(Clock.systemUTC().instant())
                    + " mensagem(ns) devolvida(s) para o reprocessamento");
            case "" -> {
                executar(url, propriedades, conexao.sync(), fila);
                return;
            }
            default -> System.err.println("Comando desconhecido: " + comando + ". Use " + CMD_LISTAR_MORTAS
                    + " ou " + CMD_REPROCESSAR_MORTAS + ".");
        }
        conexao.close();
        cliente.shutdown();
    }

    private static void executar(String url, Properties propriedades, RedisCommands<String, String> comandos,
                                 FilaReprocessamento fila) throws InterruptedException {
        Map<Origem, Aplicador> aplicadores;
        try {
            aplicadores = CarregadorAplicadores.carregar(propriedades);
        } catch (RuntimeException e) {
            LOG.error("Não foi possível criar os aplicadores: {}", e.getMessage(), e);
            System.exit(1);
            return;
        }
        Clock relogio = Clock.systemUTC();
        EstatisticasIntegrador estatisticas = new EstatisticasIntegrador();
        ProcessadorSincronizacao processador = new ProcessadorSincronizacao(aplicadores,
                new RegistroIdempotenciaRedis(comandos), fila, PoliticaReprocessamento.padrao(), estatisticas,
                relogio);
        Integrador integrador = new Integrador(processador, fila, estatisticas, relogio);
        RedisListenerServer servidor = new RedisListenerServer(url, integrador.receptor());
        CountDownLatch encerrar = new CountDownLatch(1);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            servidor.close();
            integrador.close();
            CarregadorAplicadores.fechar(aplicadores);
            encerrar.countDown();
        }, "encerramento-integrador"));
        try {
            servidor.iniciar();
        } catch (RuntimeException e) {
            LOG.error("Não foi possível assinar o canal no Redis em {}: {}", url, e.getMessage());
            System.exit(1);
        }
        integrador.iniciar(INTERVALO_REPROCESSAMENTO, INTERVALO_RESUMO);
        encerrar.await();
    }

    /**
     * Escreve as mensagens mortas, uma por bloco.
     *
     * @param fila  fila a consultar
     * @param saida onde escrever
     */
    static void listarMortas(FilaReprocessamento fila, PrintStream saida) {
        List<MensagemMorta> mortas = fila.listarMortas();
        if (mortas.isEmpty()) {
            saida.println("Nenhuma mensagem morta.");
            return;
        }
        saida.println(mortas.size() + " mensagem(ns) morta(s), da mais nova para a mais antiga:");
        for (MensagemMorta morta : mortas) {
            saida.println("- " + morta.registradaEm() + " · " + morta.falhas() + " falha(s) · " + morta.erro());
            saida.println("  " + morta.mensagem());
        }
    }
}
