package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.sincronizacao.FalhaAplicacaoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class IntegradorTest {

    private final RelogioAjustavel relogio = new RelogioAjustavel(Eventos.AGORA);
    private final FilaEmMemoria fila = new FilaEmMemoria();
    private final EstatisticasIntegrador estatisticas = new EstatisticasIntegrador();
    private final AplicadorFalso mongo = new AplicadorFalso(Origem.BD2);

    private Integrador integrador() {
        ProcessadorSincronizacao processador = new ProcessadorSincronizacao(Map.of(Origem.BD2, mongo),
                eventId -> true, fila, PoliticaReprocessamento.padrao(), estatisticas, relogio);
        return new Integrador(processador, fila, estatisticas, relogio);
    }

    @Test
    @DisplayName("o receptor só enfileira; o evento é aplicado na thread do integrador")
    void deveAplicarNaThreadDoIntegradorQuandoMensagemRecebida() {
        List<String> threads = new java.util.concurrent.CopyOnWriteArrayList<>();
        mongo.responder(e -> {
            threads.add(Thread.currentThread().getName());
            return br.ufg.inf.canteiro.comum.sincronizacao.ResultadoAplicacao.APLICADO;
        });
        try (Integrador integrador = integrador()) {
            integrador.receptor().processar(CanalRedis.CRUD, Eventos.evento(Origem.BD1).paraJson());

            assertThat(integrador.aguardarOcioso(Duration.ofSeconds(5))).isTrue();
        }

        assertThat(threads).containsExactly("integrador-sincronizacao");
        assertThat(estatisticas.getAplicados()).isEqualTo(1);
    }

    @Test
    @DisplayName("reprocessa só os eventos cuja hora já chegou")
    void deveReprocessarSoVencidosQuandoRodadaExecuta() {
        String json = Eventos.evento(Origem.BD1).paraJson();
        fila.agendar(new ItemReprocessamento(json, 1, "x"), Eventos.AGORA.minusSeconds(1));
        fila.agendar(new ItemReprocessamento(json, 2, "y"), Eventos.AGORA.plusSeconds(30));

        try (Integrador integrador = integrador()) {
            assertThat(integrador.reprocessarVencidos()).isEqualTo(1);
        }

        assertThat(mongo.recebidos()).hasSize(1);
        assertThat(fila.pendentes()).isEqualTo(1);
    }

    @Test
    @DisplayName("as tarefas periódicas reprocessam a fila sozinhas")
    void deveReprocessarPeriodicamenteQuandoIniciado() throws InterruptedException {
        mongo.responder(AplicadorFalso.lancar(FalhaAplicacaoException.recuperavel("pai ausente", null)));
        fila.agendar(new ItemReprocessamento(Eventos.evento(Origem.BD1).paraJson(), 0, "x"), Instant.EPOCH);

        try (Integrador integrador = integrador()) {
            integrador.iniciar(Duration.ofMillis(20), Duration.ofMillis(20));
            long limite = System.nanoTime() + Duration.ofSeconds(5).toNanos();
            while (estatisticas.getReagendados() == 0 && System.nanoTime() < limite) {
                Thread.sleep(10);
            }
        }

        assertThat(estatisticas.getReagendados()).isEqualTo(1);
        assertThat(fila.pendentes()).isEqualTo(1);
    }

    @Test
    @DisplayName("falha ao consultar a fila não derruba a rodada")
    void naoDeveLancarQuandoFilaIndisponivel() {
        FilaEmMemoria quebrada = new FilaEmMemoria() {
            @Override
            public synchronized List<ItemReprocessamento> retirarVencidos(Instant agora, int limite) {
                throw new IllegalStateException("Redis fora");
            }
        };
        ProcessadorSincronizacao processador = new ProcessadorSincronizacao(Map.of(), e -> true, quebrada,
                PoliticaReprocessamento.padrao(), estatisticas, relogio);

        try (Integrador integrador = new Integrador(processador, quebrada, estatisticas, relogio)) {
            assertThat(integrador.reprocessarVencidos()).isZero();
        }
    }

    @Test
    @DisplayName("depois de fechado, não aceita mais trabalho")
    void deveRecusarEsperaQuandoFechado() {
        Integrador integrador = integrador();
        integrador.close();

        assertThat(integrador.aguardarOcioso(Duration.ofMillis(100))).isFalse();
    }
}
