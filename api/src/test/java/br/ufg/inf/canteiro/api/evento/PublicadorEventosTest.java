package br.ufg.inf.canteiro.api.evento;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.documento.EventoPendente;
import br.ufg.inf.canteiro.api.mapper.ObraMapper;
import br.ufg.inf.canteiro.api.repositorio.EventoPendenteRepositorio;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.evento.CanalRedis;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublicadorEventosTest {

    @Mock
    private EventoPendenteRepositorio repositorio;

    private final ObraDTO obra = ObraMapper.paraDTO(Exemplos.obraDoc(StatusObra.PLANEJADA));

    @Test
    @DisplayName("publicar: envia o JSON do evento (origem BD2) no crud-channel e não usa o outbox")
    void devePublicarNoCanalQuandoRedisDisponivel() {
        List<String[]> publicados = new ArrayList<>();
        PublicadorEventos publicador = publicador((canal, msg) -> publicados.add(new String[]{canal, msg}));

        EventoSincronizacao evento = publicador.publicar(TipoOperacao.CREATE, obra);

        assertThat(publicados).hasSize(1);
        assertThat(publicados.getFirst()[0]).isEqualTo(CanalRedis.CRUD);
        EventoSincronizacao lido = EventoSincronizacao.deJson(publicados.getFirst()[1]);
        assertThat(lido.eventId()).isEqualTo(evento.eventId());
        assertThat(lido.source()).isEqualTo(Origem.BD2);
        assertThat(lido.entity()).isEqualTo("Obra");
        assertThat(lido.timestamp()).isEqualTo(Exemplos.AGORA_BRUTO);
        assertThat(lido.dados(ObraDTO.class)).isEqualTo(obra);
        verifyNoInteractions(repositorio);
    }

    @Test
    @DisplayName("publicar: falha do Redis grava o evento no outbox e não propaga a exceção")
    void deveGravarNoOutboxQuandoRedisFalha() {
        PublicadorEventos publicador = publicador((canal, msg) -> {
            throw new IllegalStateException("Connection refused");
        });

        EventoSincronizacao evento = publicador.publicar(TipoOperacao.UPDATE, obra);

        ArgumentCaptor<EventoPendente> pendente = ArgumentCaptor.forClass(EventoPendente.class);
        verify(repositorio).save(pendente.capture());
        assertThat(pendente.getValue().getEventId()).isEqualTo(evento.eventId());
        assertThat(pendente.getValue().getJson()).isEqualTo(evento.paraJson());
        assertThat(pendente.getValue().getOperacao()).isEqualTo("UPDATE");
        assertThat(pendente.getValue().getEntidade()).isEqualTo("Obra");
        assertThat(pendente.getValue().getTentativas()).isEqualTo(1);
        assertThat(pendente.getValue().getUltimoErro()).contains("Connection refused");
    }

    @Test
    @DisplayName("publicar: nem a falha do Redis nem a do outbox fazem a escrita falhar")
    void naoDeveLancarQuandoRedisEOutboxFalham() {
        when(repositorio.save(any(EventoPendente.class))).thenThrow(new IllegalStateException("Mongo fora"));
        PublicadorEventos publicador = publicador((canal, msg) -> {
            throw new IllegalStateException("Redis fora");
        });

        assertThatCode(() -> publicador.publicar(TipoOperacao.DELETE,
                new ObraDTO(obra.id(), obra.criadoEm(), obra.atualizadoEm(), true, obra.nome(), obra.endereco(),
                        obra.cidade(), obra.uf(), obra.responsavelTecnico(), obra.dataInicio(),
                        obra.dataPrevistaFim(), obra.status())))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("publicar: com o canal Lettuce real e o Redis inacessível, o evento vai para o outbox")
    void deveGravarNoOutboxQuandoRedisInacessivelComLettuce() {
        CanalRedisLettuce canal = new CanalRedisLettuce("redis://127.0.0.1:1", Duration.ofMillis(500),
                Duration.ofSeconds(10), Exemplos.RELOGIO);
        try {
            PublicadorEventos publicador = new PublicadorEventos(canal,
                    new OutboxMongo(repositorio, canal, Exemplos.RELOGIO), Exemplos.RELOGIO);

            boolean publicado = publicador.publicar(EventoSincronizacao.criar(TipoOperacao.CREATE, Origem.BD2, obra,
                    Exemplos.AGORA));

            assertThat(publicado).isFalse();
            verify(repositorio).save(any(EventoPendente.class));
        } finally {
            canal.destroy();
        }
    }

    private PublicadorEventos publicador(CanalPublicacao canal) {
        return new PublicadorEventos(canal, new OutboxMongo(repositorio, canal, Exemplos.RELOGIO), Exemplos.RELOGIO);
    }
}
