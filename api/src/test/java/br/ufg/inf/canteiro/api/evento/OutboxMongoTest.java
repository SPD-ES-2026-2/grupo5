package br.ufg.inf.canteiro.api.evento;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.documento.EventoPendente;
import br.ufg.inf.canteiro.api.mapper.MaterialMapper;
import br.ufg.inf.canteiro.api.repositorio.EventoPendenteRepositorio;
import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxMongoTest {

    @Mock
    private EventoPendenteRepositorio repositorio;

    private static EventoPendente pendente() {
        EventoSincronizacao evento = EventoSincronizacao.criar(TipoOperacao.CREATE, Origem.BD2,
                MaterialMapper.paraDTO(Exemplos.materialDoc("Cimento CP-II 50 kg", Unidade.SACO, "35.90")),
                Exemplos.ANTES);
        return EventoPendente.de(evento, "Redis fora", Exemplos.ANTES);
    }

    @Test
    @DisplayName("reenviar: publica o mesmo JSON (mesmo eventId) e remove do outbox")
    void deveReenviarERemoverQuandoRedisVolta() {
        EventoPendente p1 = pendente();
        EventoPendente p2 = pendente();
        when(repositorio.findTop100ByOrderByCriadoEmAsc()).thenReturn(List.of(p1, p2));
        List<String> publicados = new ArrayList<>();
        OutboxMongo outbox = new OutboxMongo(repositorio, (canal, msg) -> {
            assertThat(canal).isEqualTo(CanalRedis.CRUD);
            publicados.add(msg);
        }, Exemplos.RELOGIO);

        int quantidade = outbox.reenviarPendentes();

        assertThat(quantidade).isEqualTo(2);
        assertThat(publicados).containsExactly(p1.getJson(), p2.getJson());
        verify(repositorio).deleteById(p1.getEventId());
        verify(repositorio).deleteById(p2.getEventId());
    }

    @Test
    @DisplayName("reenviar: na primeira falha registra a tentativa e interrompe a rodada")
    void deveRegistrarTentativaEPararQuandoRedisContinuaFora() {
        EventoPendente p1 = pendente();
        EventoPendente p2 = pendente();
        when(repositorio.findTop100ByOrderByCriadoEmAsc()).thenReturn(List.of(p1, p2));
        OutboxMongo outbox = new OutboxMongo(repositorio, (canal, msg) -> {
            throw new IllegalStateException("ainda fora");
        }, Exemplos.RELOGIO);

        int quantidade = outbox.reenviarPendentes();

        assertThat(quantidade).isZero();
        assertThat(p1.getTentativas()).isEqualTo(2);
        assertThat(p1.getUltimoErro()).isEqualTo("ainda fora");
        assertThat(p1.getUltimaTentativa()).isEqualTo(Exemplos.AGORA_BRUTO);
        assertThat(p2.getTentativas()).isEqualTo(1);
        verify(repositorio).save(p1);
        verify(repositorio, never()).deleteById(anyString());
    }

    @Test
    @DisplayName("reenviar: MongoDB fora do ar não derruba a tarefa agendada")
    void naoDeveLancarQuandoMongoIndisponivel() {
        when(repositorio.findTop100ByOrderByCriadoEmAsc()).thenThrow(new IllegalStateException("Mongo fora"));
        OutboxMongo outbox = new OutboxMongo(repositorio, (canal, msg) -> { }, Exemplos.RELOGIO);

        assertThat(outbox.reenviarPendentes()).isZero();
    }
}
