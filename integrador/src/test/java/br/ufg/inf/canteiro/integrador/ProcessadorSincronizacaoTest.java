package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.sincronizacao.Aplicador;
import br.ufg.inf.canteiro.comum.sincronizacao.FalhaAplicacaoException;
import br.ufg.inf.canteiro.comum.sincronizacao.ResultadoAplicacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessadorSincronizacaoTest {

    private final RelogioAjustavel relogio = new RelogioAjustavel(Eventos.AGORA);
    private final FilaEmMemoria fila = new FilaEmMemoria();
    private final EstatisticasIntegrador estatisticas = new EstatisticasIntegrador();
    private final Set<String> vistos = new HashSet<>();
    private AplicadorFalso sqlite;
    private AplicadorFalso mongo;

    @BeforeEach
    void preparar() {
        sqlite = new AplicadorFalso(Origem.BD1);
        mongo = new AplicadorFalso(Origem.BD2);
    }

    private ProcessadorSincronizacao processador(Map<Origem, Aplicador> aplicadores) {
        return new ProcessadorSincronizacao(aplicadores, vistos::add, fila, PoliticaReprocessamento.padrao(),
                estatisticas, relogio);
    }

    private ProcessadorSincronizacao processador() {
        return processador(Map.of(Origem.BD1, sqlite, Origem.BD2, mongo));
    }

    @Test
    @DisplayName("evento do canteiro (BD1) é aplicado no MongoDB (BD2) e vice-versa")
    void deveAplicarNoBancoOpostoQuandoEventoChega() {
        EventoSincronizacao doCanteiro = Eventos.evento(Origem.BD1);
        EventoSincronizacao doEscritorio = Eventos.evento(Origem.BD2);

        processador().processar(CanalRedis.CRUD, doCanteiro.paraJson());
        processador().processar(CanalRedis.CRUD, doEscritorio.paraJson());

        assertThat(mongo.recebidos()).containsExactly(doCanteiro);
        assertThat(sqlite.recebidos()).containsExactly(doEscritorio);
        assertThat(estatisticas.getAplicados()).isEqualTo(2);
        assertThat(estatisticas.getRecebidos()).isEqualTo(2);
    }

    @Test
    @DisplayName("evento repetido (mesmo eventId) é aplicado uma vez só")
    void deveDescartarQuandoEventoRepetido() {
        String json = Eventos.evento(Origem.BD1).paraJson();
        ProcessadorSincronizacao processador = processador();

        processador.processar(CanalRedis.CRUD, json);
        processador.processar(CanalRedis.CRUD, json);

        assertThat(mongo.recebidos()).hasSize(1);
        assertThat(estatisticas.getDuplicados()).isEqualTo(1);
    }

    @Test
    @DisplayName("conta o descarte pela regra última escrita vence")
    void deveContarDescarteQuandoDestinoMaisRecente() {
        mongo.responder(e -> ResultadoAplicacao.DESCARTADO_LWW);

        processador().processar(CanalRedis.CRUD, Eventos.evento(Origem.BD1).paraJson());

        assertThat(estatisticas.getDescartadosLww()).isEqualTo(1);
        assertThat(estatisticas.getAplicados()).isZero();
        assertThat(fila.agendados).isEmpty();
    }

    @Test
    @DisplayName("mensagem que não é evento vai direto para as mensagens mortas")
    void deveEnviarParaMortasQuandoMensagemInvalida() {
        processador().processar(CanalRedis.CRUD, "não é JSON");

        assertThat(fila.mortas).singleElement().satisfies(m -> {
            assertThat(m.mensagem()).isEqualTo("não é JSON");
            assertThat(m.erro()).startsWith("mensagem inválida");
            assertThat(m.falhas()).isZero();
        });
        assertThat(estatisticas.getInvalidos()).isEqualTo(1);
    }

    @Test
    @DisplayName("sem aplicador para o destino, o evento é só registrado e não marca a idempotência")
    void deveIgnorarQuandoNaoHaAplicadorParaDestino() {
        EventoSincronizacao evento = Eventos.evento(Origem.BD2);

        processador(Map.of(Origem.BD2, mongo)).processar(CanalRedis.CRUD, evento.paraJson());

        assertThat(estatisticas.getSemAplicador()).isEqualTo(1);
        assertThat(vistos).doesNotContain(evento.eventId());
        assertThat(fila.agendados).isEmpty();
        assertThat(fila.mortas).isEmpty();
    }

    @Test
    @DisplayName("falha recuperável agenda nova tentativa em 1 s")
    void deveAgendarNovaTentativaQuandoFalhaRecuperavel() {
        mongo.responder(AplicadorFalso.lancar(FalhaAplicacaoException.recuperavel("obra ainda não chegou", null)));
        String json = Eventos.evento(Origem.BD1).paraJson();

        processador().processar(CanalRedis.CRUD, json);

        assertThat(fila.agendados).singleElement().satisfies(a -> {
            assertThat(a.item()).isEqualTo(new ItemReprocessamento(json, 1, "obra ainda não chegou"));
            assertThat(a.quando()).isEqualTo(Eventos.AGORA.plusSeconds(1));
        });
        assertThat(estatisticas.getReagendados()).isEqualTo(1);
    }

    @Test
    @DisplayName("exceção inesperada do aplicador também é tratada como recuperável")
    void deveAgendarQuandoAplicadorLancaExcecaoQualquer() {
        mongo.responder(AplicadorFalso.lancar(new IllegalStateException("conexão recusada")));

        processador().processar(CanalRedis.CRUD, Eventos.evento(Origem.BD1).paraJson());

        assertThat(fila.agendados).singleElement()
                .satisfies(a -> assertThat(a.item().ultimoErro()).isEqualTo("IllegalStateException: conexão recusada"));
    }

    @Test
    @DisplayName("falha definitiva vai direto para as mensagens mortas")
    void deveEnviarParaMortasQuandoFalhaDefinitiva() {
        mongo.responder(AplicadorFalso.lancar(FalhaAplicacaoException.definitiva("dados inválidos", null)));

        processador().processar(CanalRedis.CRUD, Eventos.evento(Origem.BD1).paraJson());

        assertThat(fila.agendados).isEmpty();
        assertThat(fila.mortas).singleElement().satisfies(m -> {
            assertThat(m.falhas()).isEqualTo(1);
            assertThat(m.erro()).isEqualTo("dados inválidos");
        });
    }

    @Test
    @DisplayName("reprocessamento bem-sucedido aplica o evento sem consultar a idempotência")
    void deveAplicarQuandoReprocessamentoDaCerto() {
        EventoSincronizacao evento = Eventos.evento(Origem.BD1);
        vistos.add(evento.eventId());

        processador().reprocessar(new ItemReprocessamento(evento.paraJson(), 1, "erro anterior"));

        assertThat(mongo.recebidos()).containsExactly(evento);
        assertThat(estatisticas.getAplicados()).isEqualTo(1);
    }

    @Test
    @DisplayName("usa as esperas 1 s, 5 s, 30 s, 2 min e 10 min e depois desiste")
    void deveSeguirBackoffEDesistirQuandoFalhasEsgotam() {
        ProcessadorSincronizacao processador = processador();
        for (int i = 0; i < 6; i++) {
            mongo.responder(AplicadorFalso.lancar(FalhaAplicacaoException.recuperavel("Mongo fora", null)));
        }
        processador.processar(CanalRedis.CRUD, Eventos.evento(Origem.BD1).paraJson());
        List<Duration> esperas = new java.util.ArrayList<>();
        while (!fila.agendados.isEmpty()) {
            FilaEmMemoria.Agendado agendado = fila.agendados.get(0);
            esperas.add(Duration.between(relogio.instant(), agendado.quando()));
            relogio.avancar(Duration.between(relogio.instant(), agendado.quando()));
            fila.retirarVencidos(relogio.instant(), 10).forEach(processador::reprocessar);
        }

        assertThat(esperas).containsExactlyElementsOf(PoliticaReprocessamento.ESPERAS_PADRAO);
        assertThat(mongo.recebidos()).hasSize(6);
        assertThat(fila.mortas).singleElement().satisfies(m -> {
            assertThat(m.falhas()).isEqualTo(6);
            assertThat(m.erro()).isEqualTo("Mongo fora");
        });
    }

    @Test
    @DisplayName("se a idempotência falhar, aplica mesmo assim (a reaplicação é inofensiva)")
    void deveAplicarQuandoIdempotenciaIndisponivel() {
        ProcessadorSincronizacao processador = new ProcessadorSincronizacao(Map.of(Origem.BD2, mongo), eventId -> {
            throw new IllegalStateException("Redis fora");
        }, fila, PoliticaReprocessamento.padrao(), estatisticas, relogio);

        processador.processar(CanalRedis.CRUD, Eventos.evento(Origem.BD1).paraJson());

        assertThat(mongo.recebidos()).hasSize(1);
    }

    @Test
    @DisplayName("se nem a fila aceitar, o evento é perdido sem derrubar o processador")
    void naoDeveLancarQuandoFilaIndisponivel() {
        FilaEmMemoria filaQuebrada = new FilaEmMemoria() {
            @Override
            public synchronized void agendar(ItemReprocessamento item, java.time.Instant quando) {
                throw new IllegalStateException("Redis fora");
            }

            @Override
            public synchronized void registrarMorta(MensagemMorta mensagem) {
                throw new IllegalStateException("Redis fora");
            }
        };
        mongo.responder(AplicadorFalso.lancar(new IllegalStateException("Mongo fora")));
        ProcessadorSincronizacao processador = new ProcessadorSincronizacao(Map.of(Origem.BD2, mongo), vistos::add,
                filaQuebrada, PoliticaReprocessamento.padrao(), estatisticas, relogio);

        processador.processar(CanalRedis.CRUD, Eventos.evento(Origem.BD1).paraJson());
        processador.processar(CanalRedis.CRUD, "lixo");

        assertThat(estatisticas.getReagendados()).isZero();
        assertThat(estatisticas.getMortos()).isZero();
    }

    @Test
    @DisplayName("reprocessamento de mensagem que não é evento vai para as mortas")
    void deveEnviarParaMortasQuandoReprocessamentoInvalido() {
        processador().reprocessar(new ItemReprocessamento("lixo", 2, "erro"));

        assertThat(fila.mortas).singleElement().satisfies(m -> assertThat(m.falhas()).isEqualTo(2));
    }

    @Test
    @DisplayName("reprocessamento sem aplicador para o destino é ignorado")
    void deveIgnorarReprocessamentoQuandoSemAplicador() {
        processador(Map.of()).reprocessar(new ItemReprocessamento(Eventos.evento(Origem.BD1).paraJson(), 1, "x"));

        assertThat(estatisticas.getSemAplicador()).isEqualTo(1);
        assertThat(fila.agendados).isEmpty();
    }
}
