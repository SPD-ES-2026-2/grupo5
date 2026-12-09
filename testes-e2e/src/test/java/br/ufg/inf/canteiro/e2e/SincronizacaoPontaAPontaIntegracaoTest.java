package br.ufg.inf.canteiro.e2e;

import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import br.ufg.inf.canteiro.comum.sincronizacao.Aplicador;
import br.ufg.inf.canteiro.desktop.service.ObraService;
import br.ufg.inf.canteiro.desktop.sync.MonitorRecebimentos;
import br.ufg.inf.canteiro.desktop.sync.PublicadorOutbox;
import br.ufg.inf.canteiro.desktop.sync.PublicadorRedisLettuce;
import br.ufg.inf.canteiro.integrador.CarregadorAplicadores;
import br.ufg.inf.canteiro.integrador.EstatisticasIntegrador;
import br.ufg.inf.canteiro.integrador.FilaReprocessamentoRedis;
import br.ufg.inf.canteiro.integrador.Integrador;
import br.ufg.inf.canteiro.integrador.PoliticaReprocessamento;
import br.ufg.inf.canteiro.integrador.ProcessadorSincronizacao;
import br.ufg.inf.canteiro.integrador.RedisListenerServer;
import br.ufg.inf.canteiro.integrador.RegistroIdempotenciaRedis;
import br.ufg.inf.canteiro.odm.Colecoes;
import br.ufg.inf.canteiro.odm.ConversorDocumentos;
import br.ufg.inf.canteiro.odm.ProvedorAplicadorMongo;
import br.ufg.inf.canteiro.orm.Banco;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import org.bson.Document;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.utility.DockerImageName;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

/**
 * Sincronização completa com Redis e MongoDB reais (contêineres): o desktop grava no SQLite e no outbox, o
 * publicador do outbox publica no {@code crud-channel}, o integrador aplica no MongoDB, e o caminho inverso
 * (evento do escritório aplicado no SQLite, com aviso de recebimento). Cobre também o integrador fora do ar,
 * o conflito resolvido por <i>last-write-wins</i>, a mensagem duplicada e o reprocessamento de um evento que
 * chegou fora de ordem.
 */
@Tag("integracao")
@DisplayName("Sincronização ponta a ponta (SQLite ↔ Redis ↔ integrador ↔ MongoDB)")
class SincronizacaoPontaAPontaIntegracaoTest {

    private static final Instant T0 = Instant.parse("2026-12-01T12:00:00Z");
    private static final Duration ESPERA = Duration.ofSeconds(15);
    private static final AtomicInteger SEQUENCIA = new AtomicInteger();

    private static GenericContainer<?> redisContainer;
    private static MongoDBContainer mongoContainer;
    private static String urlRedis;
    private static RedisClient clienteRedis;
    private static StatefulRedisConnection<String, String> redis;
    private static MongoClient clienteMongo;

    @TempDir
    Path pasta;

    private String urlSqlite;
    private String uriMongo;
    private MongoCollection<Document> obrasMongo;
    private RelogioAjustavel relogioDesktop;
    private Banco banco;
    private Repositorios repos;
    private ObraService obras;
    private PublicadorOutbox publicador;
    private MonitorRecebimentos recebidos;

    private Map<Origem, Aplicador> aplicadores;
    private EstatisticasIntegrador estatisticas;
    private Integrador integrador;
    private RedisListenerServer servidor;
    private StatefulRedisConnection<String, String> conexaoIntegrador;

    @BeforeAll
    static void subirContainers() {
        redisContainer = new GenericContainer<>(DockerImageName.parse("redis:7-alpine")).withExposedPorts(6379);
        redisContainer.start();
        mongoContainer = new MongoDBContainer(DockerImageName.parse("mongo:7"));
        mongoContainer.start();
        urlRedis = "redis://" + redisContainer.getHost() + ":" + redisContainer.getMappedPort(6379);
        clienteRedis = RedisClient.create(urlRedis);
        redis = clienteRedis.connect();
        clienteMongo = MongoClients.create(mongoContainer.getConnectionString());
    }

    @AfterAll
    static void descerContainers() {
        if (redis != null) {
            redis.close();
            clienteRedis.shutdown();
        }
        if (clienteMongo != null) {
            clienteMongo.close();
        }
        if (mongoContainer != null) {
            mongoContainer.stop();
        }
        if (redisContainer != null) {
            redisContainer.stop();
        }
    }

    @BeforeEach
    void prepararDesktop() {
        redis.sync().flushall();
        String nomeBanco = "canteiro_e2e_" + SEQUENCIA.incrementAndGet();
        uriMongo = mongoContainer.getReplicaSetUrl(nomeBanco);
        obrasMongo = clienteMongo.getDatabase(nomeBanco).getCollection(Colecoes.OBRAS);

        urlSqlite = "jdbc:sqlite:" + pasta.resolve("canteiro.sqlite");
        relogioDesktop = new RelogioAjustavel(T0);
        banco = new Banco(urlSqlite, relogioDesktop);
        repos = new Repositorios(banco);
        obras = new ObraService(repos, relogioDesktop);
        publicador = new PublicadorOutbox(repos.outbox(), new PublicadorRedisLettuce(urlRedis), relogioDesktop);
        recebidos = new MonitorRecebimentos(repos.recebimentos(), Instant.EPOCH);
    }

    @AfterEach
    void encerrar() {
        pararIntegrador();
        publicador.close();
        banco.close();
    }

    // ------------------------------------------------------------------ cenários

    @Test
    @DisplayName("obra criada no desktop chega ao MongoDB pelo outbox, Redis e integrador")
    void deveLevarObraDoDesktopAoMongoQuandoTudoEstaNoAr() {
        iniciarIntegrador();

        ObraDTO obra = obras.salvar(novaObra("Edifício Cerrado"));
        assertThat(publicador.publicarPendentes()).isEqualTo(1);

        Document documento = esperarDocumento(obra.id(), d -> "Edifício Cerrado".equals(d.getString("nome")));
        ObraDTO noEscritorio = ConversorDocumentos.paraDTO(documento, ObraDTO.class);
        assertThat(noEscritorio).isEqualTo(repos.obras().buscarPorId(obra.id()).orElseThrow());
        assertThat(publicador.status().integradorOnline()).isTrue();
        assertThat(repos.outbox().contarPendentes()).isZero();
        assertThat(estatisticas.getAplicados()).isEqualTo(1);
    }

    @Test
    @DisplayName("com o integrador fora do ar, o evento fica no outbox e é entregue quando ele volta")
    void deveSegurarNoOutboxQuandoIntegradorForaDoAr() {
        ObraDTO obra = obras.salvar(novaObra("Residencial Buriti"));

        assertThat(publicador.publicarPendentes()).isZero();
        assertThat(publicador.status().redisOnline()).isTrue();
        assertThat(publicador.status().integradorOnline()).isFalse();
        assertThat(publicador.status().pendentes()).isEqualTo(1);
        assertThat(obrasMongo.countDocuments()).isZero();

        iniciarIntegrador();
        assertThat(publicador.publicarPendentes()).isEqualTo(1);

        esperarDocumento(obra.id(), d -> "Residencial Buriti".equals(d.getString("nome")));
        assertThat(publicador.status().pendentes()).isZero();
        assertThat(publicador.status().integradorOnline()).isTrue();
    }

    @Test
    @DisplayName("alteração do escritório é aplicada no SQLite e acende o aviso de recebimento no desktop")
    void deveAplicarNoSqliteQuandoEscritorioAltera() {
        iniciarIntegrador();
        ObraDTO doEscritorio = new ObraDTO("6f0d9c1e-1111-4a8e-9d55-000000000001", T0, T0, false,
                "Galpão Anhanguera", "Av. Anhanguera, 500", "Goiânia", "GO", null,
                LocalDate.of(2026, 3, 1), LocalDate.of(2027, 3, 1), StatusObra.EM_ANDAMENTO);

        publicarDoEscritorio(TipoOperacao.CREATE, doEscritorio);

        esperar("obra do escritório no SQLite", () -> repos.obras().buscarPorId(doEscritorio.id()).isPresent());
        assertThat(repos.obras().buscarPorId(doEscritorio.id())).contains(doEscritorio);
        assertThat(recebidos.contarNovos()).isEqualTo(1);
        // aplicar o que veio de fora não gera evento de volta (sem eco)
        assertThat(repos.outbox().contarPendentes()).isZero();
    }

    @Test
    @DisplayName("conflito: a escrita mais recente (escritório) vence nos dois bancos")
    void deveConvergirParaEscritaMaisRecenteQuandoHaConflito() {
        iniciarIntegrador();
        ObraDTO obra = obras.salvar(novaObra("Obra Original"));
        publicador.publicarPendentes();
        esperarDocumento(obra.id(), d -> "Obra Original".equals(d.getString("nome")));

        // canteiro sem rede edita às 13h: o evento fica no outbox
        relogioDesktop.avancar(Duration.ofHours(1));
        ObraDTO local = obras.salvar(renomear(repos.obras().buscarPorId(obra.id()).orElseThrow(), "Nome do Canteiro"));
        assertThat(local.atualizadoEm()).isEqualTo(T0.plus(Duration.ofHours(1)));

        // escritório edita às 14h: a API grava no MongoDB e publica
        ObraDTO remoto = renomear(local, "Nome do Escritório", T0.plus(Duration.ofHours(2)));
        obrasMongo.replaceOne(Filters.eq(ConversorDocumentos.ID, remoto.id()),
                ConversorDocumentos.paraDocumento(remoto), new ReplaceOptions().upsert(true));
        publicarDoEscritorio(TipoOperacao.UPDATE, remoto);
        esperar("edição do escritório no SQLite",
                () -> "Nome do Escritório".equals(repos.obras().buscarPorId(obra.id()).orElseThrow().nome()));

        // a rede volta: o evento antigo do canteiro chega ao MongoDB e é descartado
        long descartadosAntes = estatisticas.getDescartadosLww();
        assertThat(publicador.publicarPendentes()).isEqualTo(1);
        esperar("descarte por LWW", () -> estatisticas.getDescartadosLww() > descartadosAntes);

        Document final_ = obrasMongo.find(Filters.eq(ConversorDocumentos.ID, obra.id())).first();
        assertThat(final_).isNotNull();
        assertThat(final_.getString("nome")).isEqualTo("Nome do Escritório");
        assertThat(repos.obras().buscarPorId(obra.id()).orElseThrow().nome()).isEqualTo("Nome do Escritório");
    }

    @Test
    @DisplayName("mensagem duplicada é aplicada uma única vez")
    void deveIgnorarDuplicadaQuandoMesmoEventoChegaDuasVezes() {
        iniciarIntegrador();
        ObraDTO doEscritorio = new ObraDTO("6f0d9c1e-2222-4a8e-9d55-000000000002", T0, T0, false,
                "Obra Duplicada", "Rua 2", "Anápolis", "GO", null, LocalDate.of(2026, 5, 4), LocalDate.of(2027, 5, 4),
                StatusObra.PLANEJADA);
        EventoSincronizacao evento = EventoSincronizacao.criar(TipoOperacao.CREATE, Origem.BD2, doEscritorio,
                Instant.now());

        redis.sync().publish(CanalRedis.CRUD, evento.paraJson());
        redis.sync().publish(CanalRedis.CRUD, evento.paraJson());

        esperar("duplicata detectada", () -> estatisticas.getDuplicados() == 1);
        assertThat(estatisticas.getAplicados()).isEqualTo(1);
        assertThat(recebidos.contarNovos()).isEqualTo(1);
    }

    @Test
    @DisplayName("etapa que chega antes da obra falha, vai para a fila e é aplicada na nova tentativa")
    void deveReprocessarQuandoEtapaChegaAntesDaObra() {
        iniciarIntegrador();
        ObraDTO obra = new ObraDTO("6f0d9c1e-3333-4a8e-9d55-000000000003", T0, T0, false, "Obra Fora de Ordem",
                "Rua 3", "Goiânia", "GO", null, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 11, 30),
                StatusObra.EM_ANDAMENTO);
        EtapaDTO etapa = new EtapaDTO("6f0d9c1e-4444-4a8e-9d55-000000000004", T0, T0, false, obra.id(),
                "Fundação", 1, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 3, 15), 0, StatusEtapa.NAO_INICIADA);

        publicarDoEscritorio(TipoOperacao.CREATE, etapa);
        esperar("etapa reagendada", () -> estatisticas.getReagendados() == 1);
        assertThat(repos.etapas().buscarPorId(etapa.id())).isEmpty();

        publicarDoEscritorio(TipoOperacao.CREATE, obra);
        esperar("etapa aplicada na nova tentativa", () -> repos.etapas().buscarPorId(etapa.id()).isPresent());
        assertThat(estatisticas.getMortos()).isZero();
        assertThat(recebidos.contarNovos()).isEqualTo(2);
    }

    // ------------------------------------------------------------------ apoio

    private void iniciarIntegrador() {
        Properties propriedades = new Properties();
        propriedades.setProperty(Banco.PROPRIEDADE_URL, urlSqlite);
        propriedades.setProperty(ProvedorAplicadorMongo.PROPRIEDADE_URI, uriMongo);
        aplicadores = CarregadorAplicadores.carregar(propriedades);
        assertThat(aplicadores).containsOnlyKeys(Origem.BD1, Origem.BD2);

        conexaoIntegrador = clienteRedis.connect();
        estatisticas = new EstatisticasIntegrador();
        FilaReprocessamentoRedis fila = new FilaReprocessamentoRedis(conexaoIntegrador.sync());
        ProcessadorSincronizacao processador = new ProcessadorSincronizacao(aplicadores,
                new RegistroIdempotenciaRedis(conexaoIntegrador.sync()), fila, PoliticaReprocessamento.padrao(),
                estatisticas, Clock.systemUTC());
        integrador = new Integrador(processador, fila, estatisticas, Clock.systemUTC());
        servidor = new RedisListenerServer(urlRedis, integrador.receptor());
        servidor.iniciar();
        integrador.iniciar(Duration.ofMillis(200), Duration.ofMinutes(10));
    }

    private void pararIntegrador() {
        if (servidor != null) {
            servidor.close();
            servidor = null;
        }
        if (integrador != null) {
            integrador.close();
            integrador = null;
        }
        if (aplicadores != null) {
            CarregadorAplicadores.fechar(aplicadores);
            aplicadores = null;
        }
        if (conexaoIntegrador != null) {
            conexaoIntegrador.close();
            conexaoIntegrador = null;
        }
    }

    private void publicarDoEscritorio(TipoOperacao operacao, RegistroSincronizavel dto) {
        EventoSincronizacao evento = EventoSincronizacao.criar(operacao, Origem.BD2, dto, dto.atualizadoEm());
        assertThat(redis.sync().publish(CanalRedis.CRUD, evento.paraJson())).isEqualTo(1);
    }

    private Document esperarDocumento(String id, java.util.function.Predicate<Document> condicao) {
        Document[] encontrado = new Document[1];
        esperar("documento " + id + " no MongoDB", () -> {
            encontrado[0] = obrasMongo.find(Filters.eq(ConversorDocumentos.ID, id)).first();
            return encontrado[0] != null && condicao.test(encontrado[0]);
        });
        return encontrado[0];
    }

    private static void esperar(String descricao, BooleanSupplier condicao) {
        long limite = System.nanoTime() + ESPERA.toNanos();
        while (System.nanoTime() < limite) {
            if (condicao.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                fail("Interrompido esperando " + descricao);
            }
        }
        fail("Tempo esgotado esperando " + descricao);
    }

    private static ObraDTO novaObra(String nome) {
        return new ObraDTO(null, null, null, false, nome, "Rua 1, 10", "Goiânia", "GO", "Eng. Ana",
                LocalDate.of(2026, 1, 5), LocalDate.of(2026, 12, 20), StatusObra.PLANEJADA);
    }

    private static ObraDTO renomear(ObraDTO obra, String nome) {
        return renomear(obra, nome, obra.atualizadoEm());
    }

    private static ObraDTO renomear(ObraDTO obra, String nome, Instant atualizadoEm) {
        return new ObraDTO(obra.id(), obra.criadoEm(), atualizadoEm, obra.excluido(), nome, obra.endereco(),
                obra.cidade(), obra.uf(), obra.responsavelTecnico(), obra.dataInicio(), obra.dataPrevistaFim(),
                obra.status());
    }
}
