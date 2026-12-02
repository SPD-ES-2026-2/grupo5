package br.ufg.inf.canteiro.comum.evento;

import br.ufg.inf.canteiro.comum.Exemplos;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventoSincronizacaoTest {

    static Stream<RegistroSincronizavel> todosOsDtos() {
        return Exemplos.umDeCadaEntidade();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("todosOsDtos")
    @DisplayName("ida e volta do evento preserva o evento e o DTO de cada entidade")
    void devePreservarEventoQuandoIdaEVolta(RegistroSincronizavel dto) {
        EventoSincronizacao evento = EventoSincronizacao.criar(TipoOperacao.CREATE, Origem.BD1, dto, Exemplos.AGORA);

        EventoSincronizacao lido = EventoSincronizacao.deJson(evento.paraJson());

        assertThat(lido).isEqualTo(evento);
        assertThat(lido.dados()).isEqualTo(dto);
        assertThat(lido.entity()).isEqualTo(NomesEntidade.nomeDe(dto));
    }

    @Test
    @DisplayName("usa os nomes de campo do tutorial, com data como texto, e os campos novos")
    void deveSeguirFormatoDoTutorialQuandoSerializa() {
        EtapaDTO etapa = Exemplos.etapa(Exemplos.id(), 1, 40);
        EventoSincronizacao evento = EventoSincronizacao.criar(TipoOperacao.UPDATE, Origem.BD2, etapa, Exemplos.AGORA);

        JsonObject json = JsonParser.parseString(evento.paraJson()).getAsJsonObject();

        assertThat(json.keySet()).containsExactlyInAnyOrder("eventId", "entity", "operation", "source", "data",
                "timestamp", "schemaVersion");
        assertThat(json.get("entity").getAsString()).isEqualTo("Etapa");
        assertThat(json.get("operation").getAsString()).isEqualTo("UPDATE");
        assertThat(json.get("source").getAsString()).isEqualTo("BD2");
        assertThat(json.get("data").getAsJsonPrimitive().isString()).isTrue();
        assertThat(json.get("timestamp").getAsString()).isEqualTo("2026-12-02T13:48:00Z");
        assertThat(json.get("schemaVersion").getAsInt()).isEqualTo(1);
        assertThat(evento.dados(EtapaDTO.class)).isEqualTo(etapa);
    }

    @Test
    @DisplayName("cada evento recebe um eventId diferente")
    void deveGerarEventIdNovoQuandoCria() {
        ObraDTO obra = Exemplos.obra();
        var a = EventoSincronizacao.criar(TipoOperacao.CREATE, Origem.BD1, obra, Exemplos.AGORA);
        var b = EventoSincronizacao.criar(TipoOperacao.CREATE, Origem.BD1, obra, Exemplos.AGORA);

        assertThat(a.eventId()).isNotEqualTo(b.eventId());
    }

    @Test
    @DisplayName("DELETE exige o DTO marcado como excluído")
    void deveRejeitarDeleteQuandoDtoNaoExcluido() {
        assertThatThrownBy(() -> EventoSincronizacao.criar(TipoOperacao.DELETE, Origem.BD1, Exemplos.obra(),
                Exemplos.AGORA)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("pedir o DTO com o tipo errado falha")
    void deveFalharQuandoTipoDoDtoNaoCorresponde() {
        var evento = EventoSincronizacao.criar(TipoOperacao.CREATE, Origem.BD1, Exemplos.obra(), Exemplos.AGORA);

        assertThatThrownBy(() -> evento.dados(EtapaDTO.class)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "não é json",
            "{}",
            "{\"eventId\":\"1\",\"entity\":\"Pedido\",\"operation\":\"CREATE\",\"source\":\"BD1\",\"data\":\"{}\",\"timestamp\":\"2026-12-02T13:48:00Z\",\"schemaVersion\":1}",
            "{\"eventId\":\"1\",\"entity\":\"Obra\",\"operation\":\"CREATE\",\"source\":\"BD1\",\"data\":\"{}\",\"timestamp\":\"2026-12-02T13:48:00Z\"}"
    })
    @DisplayName("JSON malformado, incompleto ou de entidade desconhecida é rejeitado")
    void deveRejeitarQuandoJsonInvalido(String json) {
        assertThatThrownBy(() -> EventoSincronizacao.deJson(json)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("origem oposta inverte BD1 e BD2")
    void deveInverterQuandoPedeOrigemOposta() {
        assertThat(Origem.BD1.oposta()).isEqualTo(Origem.BD2);
        assertThat(Origem.BD2.oposta()).isEqualTo(Origem.BD1);
        assertThat(CanalRedis.chaveEventoProcessado("abc")).isEqualTo("canteiro:sync:evt:abc");
    }
}
