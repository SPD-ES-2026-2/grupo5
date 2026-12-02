package br.ufg.inf.canteiro.orm.outbox;

import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import br.ufg.inf.canteiro.orm.Exemplos;
import br.ufg.inf.canteiro.orm.TesteComBanco;
import br.ufg.inf.canteiro.orm.modelo.RegistroOutbox;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static br.ufg.inf.canteiro.orm.Exemplos.AGORA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OutboxTest extends TesteComBanco {

    @Test
    @DisplayName("cada escrita (CREATE, UPDATE, DELETE) gera exatamente um registro no outbox")
    void deveGerarUmRegistroQuandoCadaEscrita() {
        ObraDTO obra = novaObra();
        assertThat(repos.outbox().contar()).isEqualTo(1);

        ObraDTO alterada = repos.obras().atualizar(obra);
        assertThat(repos.outbox().contar()).isEqualTo(2);

        repos.obras().excluir(obra.id());
        assertThat(repos.outbox().contar()).isEqualTo(3);

        assertThat(repos.outbox().listarTodos()).extracting(RegistroOutbox::getOperacao)
                .containsExactly(TipoOperacao.CREATE, TipoOperacao.UPDATE, TipoOperacao.DELETE);
        assertThat(repos.outbox().listarTodos().get(1).evento().dados(ObraDTO.class)).isEqualTo(alterada);
    }

    @Test
    @DisplayName("o payload é o EventoSincronizacao completo, com id = eventId e origem BD1")
    void deveGravarEventoCompletoQuandoRegistra() {
        ObraDTO obra = novaObra();

        RegistroOutbox registro = repos.outbox().listarTodos().get(0);
        EventoSincronizacao evento = EventoSincronizacao.deJson(registro.getPayload());

        assertThat(registro.getId()).isEqualTo(evento.eventId());
        assertThat(registro.getEntidade()).isEqualTo(NomesEntidade.OBRA).isEqualTo(evento.entity());
        assertThat(evento.source()).isEqualTo(Origem.BD1);
        assertThat(evento.operation()).isEqualTo(TipoOperacao.CREATE);
        assertThat(evento.timestamp()).isEqualTo(AGORA);
        assertThat(evento.dados(ObraDTO.class)).isEqualTo(obra);
        assertThat(registro.isPendente()).isTrue();
        assertThat(registro.getTentativas()).isZero();
    }

    @Test
    @DisplayName("rollback da transação não deixa registro órfão no outbox")
    void naoDeveDeixarOutboxOrfaoQuandoTransacaoDesfeita() {
        assertThatThrownBy(() -> repos.emTransacao(() -> {
            novaObra();
            novaObra();
            throw new IllegalStateException("falha simulada depois das escritas");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(repos.outbox().contar()).isZero();
        assertThat(repos.obras().contar()).isZero();
    }

    @Test
    @DisplayName("escrita rejeitada pela validação não gera outbox")
    void naoDeveGerarOutboxQuandoValidacaoFalha() {
        ObraDTO o = Exemplos.obra();
        ObraDTO invalida = new ObraDTO(null, null, null, false, "", o.endereco(), o.cidade(), o.uf(), null,
                o.dataInicio(), o.dataPrevistaFim(), o.status());

        assertThatThrownBy(() -> repos.obras().inserir(invalida)).isInstanceOf(ValidacaoException.class);

        assertThat(repos.outbox().contar()).isZero();
    }

    @Test
    @DisplayName("várias escritas numa transação só são confirmadas juntas, com seus eventos")
    void deveConfirmarTudoQuandoTransacaoTerminaBem() {
        repos.emTransacao(() -> {
            ObraDTO obra = novaObra();
            novaEtapa(obra.id(), 1);
            return obra;
        });

        assertThat(repos.outbox().listarTodos()).extracting(RegistroOutbox::getEntidade)
                .containsExactly(NomesEntidade.OBRA, NomesEntidade.ETAPA);
    }

    @Test
    @DisplayName("listarPendentes respeita a ordem de gravação e o limite")
    void deveListarPendentesEmOrdemQuandoHaLimite() {
        ObraDTO a = repos.obras().inserir(Exemplos.obra("Obra A"));
        ObraDTO b = repos.obras().inserir(Exemplos.obra("Obra B"));
        repos.obras().inserir(Exemplos.obra("Obra C"));

        List<RegistroOutbox> pendentes = repos.outbox().listarPendentes(2);

        assertThat(pendentes).extracting(r -> r.evento().dados().id()).containsExactly(a.id(), b.id());
        assertThat(pendentes.get(0).getCriadoEm()).isBefore(pendentes.get(1).getCriadoEm());
    }

    @Test
    @DisplayName("marcarPublicado tira o registro dos pendentes")
    void deveTirarDosPendentesQuandoMarcaPublicado() {
        novaObra();
        novaObra();
        RegistroOutbox primeiro = repos.outbox().listarPendentes(10).get(0);
        relogio.avancar(Duration.ofSeconds(10));

        assertThat(repos.outbox().marcarPublicado(primeiro.getId())).isTrue();

        assertThat(repos.outbox().contarPendentes()).isEqualTo(1);
        assertThat(repos.outbox().listarPendentes(10)).extracting(RegistroOutbox::getId)
                .doesNotContain(primeiro.getId());
        assertThat(repos.outbox().buscarPorId(primeiro.getId())).map(RegistroOutbox::getPublicadoEm)
                .contains(AGORA.plusSeconds(10));
    }

    @Test
    @DisplayName("incrementarTentativas soma falhas e mantém pendente")
    void deveSomarTentativasQuandoPublicacaoFalha() {
        novaObra();
        String id = repos.outbox().listarPendentes(1).get(0).getId();

        repos.outbox().incrementarTentativas(id);
        repos.outbox().incrementarTentativas(id);

        RegistroOutbox registro = repos.outbox().buscarPorId(id).orElseThrow();
        assertThat(registro.getTentativas()).isEqualTo(2);
        assertThat(registro.isPendente()).isTrue();
    }

    @Test
    @DisplayName("operações sobre id inexistente devolvem false; limite não positivo é rejeitado")
    void deveTratarCasosInvalidosQuandoIdOuLimiteRuins() {
        assertThat(repos.outbox().marcarPublicado(Exemplos.id())).isFalse();
        assertThat(repos.outbox().incrementarTentativas(null)).isFalse();
        assertThat(repos.outbox().buscarPorId(null)).isEmpty();
        assertThatThrownBy(() -> repos.outbox().listarPendentes(0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("o gravador, usado fora de transação, abre a sua e mantém criado_em crescente")
    void deveManterOrdemQuandoGravadorUsadoDiretamente() {
        ObraDTO obra = novaObra();
        GravadorOutbox gravador = new GravadorOutbox(banco);

        EventoSincronizacao e1 = gravador.registrar(TipoOperacao.UPDATE, obra);
        EventoSincronizacao e2 = gravador.registrar(TipoOperacao.UPDATE, obra);

        RegistroOutbox r1 = repos.outbox().buscarPorId(e1.eventId()).orElseThrow();
        RegistroOutbox r2 = repos.outbox().buscarPorId(e2.eventId()).orElseThrow();
        assertThat(r2.getCriadoEm()).isAfter(r1.getCriadoEm());
        assertThatThrownBy(() -> gravador.registrar(TipoOperacao.DELETE, obra))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
