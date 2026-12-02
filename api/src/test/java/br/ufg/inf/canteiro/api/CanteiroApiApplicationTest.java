package br.ufg.inf.canteiro.api;

import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.servico.ObraServico;
import br.ufg.inf.canteiro.api.web.ObraControlador;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sobe o contexto completo sem MongoDB nem Redis: a conexão com os dois é preguiçosa, então a aplicação
 * precisa inicializar mesmo com eles fora do ar.
 */
@SpringBootTest(properties = {
        "spring.mongodb.uri=mongodb://127.0.0.1:1/canteiro-teste?serverSelectionTimeoutMS=200",
        "canteiro.redis.url=redis://127.0.0.1:1",
        "canteiro.mongo.intervalo-indices=1h",
        "canteiro.outbox.intervalo=1h"})
class CanteiroApiApplicationTest {

    @Autowired
    private ApplicationContext contexto;

    @Test
    @DisplayName("contexto: inicializa sem MongoDB e sem Redis disponíveis")
    void deveInicializarQuandoMongoERedisIndisponiveis() {
        assertThat(contexto.getBean(ObraControlador.class)).isNotNull();
        assertThat(contexto.getBean(ObraServico.class)).isNotNull();
        assertThat(contexto.getBean(PublicadorEventos.class)).isNotNull();
        assertThat(contexto.getBean(Clock.class).getZone().getId()).isEqualTo("America/Sao_Paulo");
    }
}
