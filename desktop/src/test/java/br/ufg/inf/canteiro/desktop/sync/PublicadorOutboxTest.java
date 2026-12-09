package br.ufg.inf.canteiro.desktop.sync;

import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.orm.Banco;
import br.ufg.inf.canteiro.orm.modelo.RegistroOutbox;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("PublicadorOutbox")
class PublicadorOutboxTest {

    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-02T13:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path pasta;

    private Banco banco;
    private Repositorios repos;
    private PublicadorRedisFake redis;
    private PublicadorOutbox publicador;

    @BeforeEach
    void preparar() {
        banco = new Banco("jdbc:sqlite:" + pasta.resolve("outbox.sqlite"), RELOGIO);
        repos = new Repositorios(banco);
        redis = new PublicadorRedisFake();
        publicador = new PublicadorOutbox(repos.outbox(), redis, RELOGIO);
    }

    @AfterEach
    void fechar() {
        publicador.close();
        banco.close();
    }

    private ObraDTO criarObra(String nome) {
        return repos.obras().inserir(new ObraDTO(null, null, null, false, nome, "Rua 1", "Goiânia", "GO", null,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), StatusObra.PLANEJADA));
    }

    @Test
    @DisplayName("publica os pendentes no crud-channel, em ordem, e marca como publicados")
    void devePublicarEMarcarQuandoRedisOnline() {
        ObraDTO obra = criarObra("Obra A");
        criarObra("Obra B");
        List<RegistroOutbox> pendentes = repos.outbox().listarPendentes(10);

        int publicados = publicador.publicarPendentes();

        assertThat(publicados).isEqualTo(2);
        assertThat(redis.canais).containsOnly(CanalRedis.CRUD);
        assertThat(redis.mensagens).containsExactly(pendentes.get(0).getPayload(), pendentes.get(1).getPayload());
        assertThat(EventoSincronizacao.deJson(redis.mensagens.get(0)).dados().id()).isEqualTo(obra.id());
        assertThat(repos.outbox().contarPendentes()).isZero();
        assertThat(repos.outbox().buscarPorId(pendentes.get(0).getId())).get()
                .extracting(RegistroOutbox::getPublicadoEm).isEqualTo(RELOGIO.instant());
        StatusSincronizacao status = publicador.status();
        assertThat(status.pendentes()).isZero();
        assertThat(status.redisOnline()).isTrue();
        assertThat(status.integradorOnline()).isTrue();
        assertThat(status.publicadosNaUltimaRodada()).isEqualTo(2);
        assertThat(status.ultimaRodada()).isEqualTo(RELOGIO.instant());
    }

    @Test
    @DisplayName("com o Redis fora, mantém pendente, incrementa tentativas e informa offline")
    void deveManterPendenteQuandoRedisOffline() {
        criarObra("Obra A");
        criarObra("Obra B");
        redis.online = false;
        String primeiro = repos.outbox().listarPendentes(1).get(0).getId();

        int publicados = publicador.publicarPendentes();

        assertThat(publicados).isZero();
        assertThat(repos.outbox().contarPendentes()).isEqualTo(2);
        assertThat(repos.outbox().buscarPorId(primeiro)).get().extracting(RegistroOutbox::getTentativas)
                .isEqualTo(1);
        assertThat(publicador.isRedisOnline()).isFalse();
        assertThat(publicador.status().pendentes()).isEqualTo(2);
    }

    @Test
    @DisplayName("falha no meio da rodada: publica os anteriores, para e retoma na rodada seguinte")
    void deveRetomarDaFalhaQuandoRedisVolta() {
        criarObra("Obra A");
        criarObra("Obra B");
        criarObra("Obra C");
        redis.falharAposPublicacoes = 1;

        assertThat(publicador.publicarPendentes()).isEqualTo(1);
        assertThat(repos.outbox().contarPendentes()).isEqualTo(2);
        assertThat(repos.outbox().listarPendentes(1).get(0).getTentativas()).isEqualTo(1);

        redis.falharAposPublicacoes = Integer.MAX_VALUE;
        assertThat(publicador.publicarPendentes()).isEqualTo(2);
        assertThat(repos.outbox().contarPendentes()).isZero();
        assertThat(redis.mensagens).hasSize(3).doesNotHaveDuplicates();
        assertThat(publicador.isRedisOnline()).isTrue();
    }

    @Test
    @DisplayName("sem pendentes, só verifica se o Redis responde")
    void deveApenasVerificarRedisQuandoNaoHaPendentes() {
        redis.online = false;

        assertThat(publicador.publicarPendentes()).isZero();
        assertThat(redis.pings).isEqualTo(1);
        assertThat(publicador.isRedisOnline()).isFalse();

        redis.online = true;
        publicador.publicarPendentes();
        assertThat(publicador.isRedisOnline()).isTrue();
        assertThat(redis.mensagens).isEmpty();
    }

    @Test
    @DisplayName("sem assinantes no canal (integrador fora), mantém pendente e informa integrador offline")
    void deveManterPendenteQuandoNinguemEscutaOCanal() {
        criarObra("Obra A");
        criarObra("Obra B");
        redis.assinantes = 0;
        String primeiro = repos.outbox().listarPendentes(1).get(0).getId();

        assertThat(publicador.publicarPendentes()).isZero();

        assertThat(repos.outbox().contarPendentes()).isEqualTo(2);
        assertThat(repos.outbox().buscarPorId(primeiro)).get().extracting(RegistroOutbox::getTentativas)
                .isEqualTo(1);
        StatusSincronizacao status = publicador.status();
        assertThat(status.redisOnline()).isTrue();
        assertThat(status.integradorOnline()).isFalse();

        redis.assinantes = 1;
        assertThat(publicador.publicarPendentes()).isEqualTo(2);
        assertThat(repos.outbox().contarPendentes()).isZero();
        assertThat(publicador.isIntegradorOnline()).isTrue();
    }

    @Test
    @DisplayName("sem pendentes, consulta os assinantes do canal para saber se o integrador está no ar")
    void deveConsultarAssinantesQuandoNaoHaPendentes() {
        redis.assinantes = 0;
        publicador.publicarPendentes();
        assertThat(publicador.isRedisOnline()).isTrue();
        assertThat(publicador.isIntegradorOnline()).isFalse();

        redis.assinantes = 1;
        publicador.publicarPendentes();
        assertThat(publicador.isIntegradorOnline()).isTrue();

        redis.online = false;
        publicador.publicarPendentes();
        assertThat(publicador.isRedisOnline()).isFalse();
        assertThat(publicador.isIntegradorOnline()).isFalse();
    }

    @Test
    @DisplayName("publica no máximo 100 eventos por rodada")
    void deveRespeitarLimiteQuandoHaMuitosPendentes() {
        for (int i = 0; i < PublicadorOutbox.LIMITE_POR_RODADA + 5; i++) {
            criarObra("Obra " + String.format("%03d", i));
        }

        assertThat(publicador.publicarPendentes()).isEqualTo(PublicadorOutbox.LIMITE_POR_RODADA);
        assertThat(repos.outbox().contarPendentes()).isEqualTo(5);
    }

    @Test
    @DisplayName("rodadas agendadas publicam em segundo plano; fechar para o agendador e o cliente Redis")
    void devePublicarEmSegundoPlanoQuandoIniciado() throws InterruptedException {
        criarObra("Obra A");

        publicador.iniciar(Duration.ofMillis(100));
        long limite = System.currentTimeMillis() + 5000;
        while (repos.outbox().contarPendentes() > 0 && System.currentTimeMillis() < limite) {
            Thread.sleep(50);
        }

        assertThat(repos.outbox().contarPendentes()).isZero();
        assertThatThrownBy(() -> publicador.iniciar(Duration.ofSeconds(1))).isInstanceOf(IllegalStateException.class);
        publicador.close();
        assertThat(redis.fechado).isTrue();
    }

    @Test
    @DisplayName("o cliente Lettuce sem servidor responde offline rapidamente, sem travar")
    void deveResponderOfflineQuandoNaoHaRedis() {
        try (PublicadorRedisLettuce lettuce = new PublicadorRedisLettuce("redis://127.0.0.1:1")) {
            assertThat(lettuce.getUrl()).isEqualTo("redis://127.0.0.1:1");
            assertThat(lettuce.disponivel()).isFalse();
            assertThatThrownBy(() -> lettuce.publicar(CanalRedis.CRUD, "{}"))
                    .isInstanceOf(RedisIndisponivelException.class);
            assertThatThrownBy(() -> lettuce.assinantes(CanalRedis.CRUD))
                    .isInstanceOf(RedisIndisponivelException.class);
        }
        assertThat(PublicadorRedisLettuce.urlConfigurada()).isNotBlank();
    }
}
