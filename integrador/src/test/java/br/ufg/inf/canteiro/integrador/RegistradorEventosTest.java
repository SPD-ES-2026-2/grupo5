package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class RegistradorEventosTest {

    static ObraDTO obra() {
        Instant agora = Instant.parse("2026-12-02T13:48:00Z");
        return new ObraDTO(UUID.randomUUID().toString(), agora, agora, false, "Residencial Ipê", "Rua 10",
                "Goiânia", "GO", null, LocalDate.of(2026, 1, 10), LocalDate.of(2027, 6, 30), StatusObra.PLANEJADA);
    }

    @Test
    @DisplayName("conta um evento válido como recebido e não inválido")
    void deveRegistrarQuandoEventoValido() {
        RegistradorEventos registrador = new RegistradorEventos();
        String json = EventoSincronizacao.criar(TipoOperacao.CREATE, Origem.BD1, obra(), Instant.now()).paraJson();

        registrador.processar(CanalRedis.CRUD, json);

        assertThat(registrador.getRecebidos()).isEqualTo(1);
        assertThat(registrador.getInvalidos()).isZero();
    }

    @Test
    @DisplayName("descarta mensagem inválida sem lançar exceção")
    void deveDescartarQuandoMensagemInvalida() {
        RegistradorEventos registrador = new RegistradorEventos();

        assertThatCode(() -> {
            registrador.processar(CanalRedis.CRUD, "texto qualquer");
            registrador.processar(CanalRedis.CRUD, "{\"entity\":\"Pedido\"}");
        }).doesNotThrowAnyException();

        assertThat(registrador.getRecebidos()).isEqualTo(2);
        assertThat(registrador.getInvalidos()).isEqualTo(2);
    }
}
