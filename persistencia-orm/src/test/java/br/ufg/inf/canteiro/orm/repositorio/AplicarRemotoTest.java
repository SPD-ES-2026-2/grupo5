package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import br.ufg.inf.canteiro.orm.Exemplos;
import br.ufg.inf.canteiro.orm.PersistenciaException;
import br.ufg.inf.canteiro.orm.TesteComBanco;
import br.ufg.inf.canteiro.orm.mapper.ObraMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static br.ufg.inf.canteiro.orm.Exemplos.AGORA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AplicarRemotoTest extends TesteComBanco {

    @Test
    @DisplayName("registro inexistente localmente é criado, sem gerar outbox")
    void deveCriarSemOutboxQuandoRegistroNaoExiste() {
        ObraDTO remota = remota(Exemplos.id(), "Obra do escritório", AGORA);

        boolean aplicado = repos.obras().aplicarRemoto(remota);

        assertThat(aplicado).isTrue();
        assertThat(repos.obras().buscarPorId(remota.id())).contains(remota);
        assertThat(repos.outbox().contar()).isZero();
    }

    @Test
    @DisplayName("evento mais novo que o registro local sobrescreve")
    void deveSobrescreverQuandoRemotoMaisNovo() {
        ObraDTO local = novaObra();
        long outboxAntes = repos.outbox().contar();
        ObraDTO remota = remota(local.id(), "Nome alterado no escritório", local.atualizadoEm().plusSeconds(60));

        assertThat(repos.obras().aplicarRemoto(remota)).isTrue();

        assertThat(repos.obras().buscarPorId(local.id())).contains(remota);
        assertThat(repos.outbox().contar()).isEqualTo(outboxAntes);
    }

    @Test
    @DisplayName("evento mais antigo que o registro local é ignorado")
    void deveIgnorarQuandoRemotoMaisAntigo() {
        ObraDTO local = novaObra();
        ObraDTO remota = remota(local.id(), "Edição velha", local.atualizadoEm().minusSeconds(60));

        assertThat(repos.obras().aplicarRemoto(remota)).isFalse();

        assertThat(repos.obras().buscarPorId(local.id())).contains(local);
    }

    @Test
    @DisplayName("empate no atualizadoEm: vence o remoto (escritório)")
    void deveAplicarQuandoEmpate() {
        ObraDTO local = novaObra();
        ObraDTO remota = remota(local.id(), "Empate vence o escritório", local.atualizadoEm());

        assertThat(repos.obras().aplicarRemoto(remota)).isTrue();

        assertThat(repos.obras().buscarPorId(local.id())).map(ObraDTO::nome).contains("Empate vence o escritório");
    }

    @Test
    @DisplayName("não valida regras de domínio: grava o estado remoto como veio")
    void naoDeveValidarQuandoAplicaRemoto() {
        ObraDTO obra = novaObra();
        EtapaDTO etapa = new EtapaDTO(Exemplos.id(), AGORA, AGORA, false, obra.id(), "Etapa remota", 1,
                obra.dataInicio(), obra.dataInicio().plusDays(10), 100, StatusEtapa.EM_ANDAMENTO);

        assertThat(repos.etapas().aplicarRemoto(etapa)).isTrue();

        assertThat(repos.etapas().buscarPorId(etapa.id())).map(EtapaDTO::status).contains(StatusEtapa.EM_ANDAMENTO);
    }

    @Test
    @DisplayName("exclusão remota é aplicada sem cascata e sem outbox")
    void deveAplicarExclusaoSemCascataQuandoRemotoExcluido() {
        ObraDTO obra = novaObra();
        EtapaDTO etapa = novaEtapa(obra.id(), 1);
        long outboxAntes = repos.outbox().contar();
        ObraDTO excluida = new ObraDTO(obra.id(), obra.criadoEm(), obra.atualizadoEm().plusSeconds(1), true,
                obra.nome(), obra.endereco(), obra.cidade(), obra.uf(), obra.responsavelTecnico(), obra.dataInicio(),
                obra.dataPrevistaFim(), obra.status());

        assertThat(repos.obras().aplicarRemoto(excluida)).isTrue();

        assertThat(repos.obras().buscarPorId(obra.id())).isEmpty();
        assertThat(repos.etapas().buscarPorId(etapa.id())).isPresent();
        assertThat(repos.outbox().contar()).isEqualTo(outboxAntes);
    }

    @Test
    @DisplayName("Repositorios despacha pelo tipo do DTO e aceita o evento recebido do canal")
    void deveDespacharPeloTipoQuandoAplicaPelaFachada() {
        ObraDTO remota = remota(Exemplos.id(), "Obra via evento", AGORA);
        EventoSincronizacao evento = EventoSincronizacao.criar(TipoOperacao.CREATE, Origem.BD2, remota, AGORA);

        assertThat(repos.aplicarRemoto(evento)).isTrue();
        assertThat(repos.aplicarRemoto(remota)).isTrue();

        assertThat(repos.obras().buscarPorId(remota.id())).contains(remota);
        assertThat(repos.porEntidade("Obra")).isSameAs(repos.obras());
        assertThatThrownBy(() -> repos.porEntidade("Inexistente")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("aceita a entidade ORMLite (saída do transformador do integrador)")
    void deveAceitarEntidadeQuandoAplicaRemoto() {
        ObraDTO remota = remota(Exemplos.id(), "Obra como entidade", AGORA);

        assertThat(repos.obras().aplicarRemoto(ObraMapper.paraEntidade(remota))).isTrue();

        assertThat(repos.obras().buscarPorId(remota.id())).contains(remota);
    }

    @Test
    @DisplayName("filho cujo pai ainda não chegou é recusado pelo banco (vai para reprocessamento)")
    void deveFalharQuandoPaiAindaNaoExiste() {
        EtapaDTO orfa = new EtapaDTO(Exemplos.id(), AGORA, AGORA, false, Exemplos.id(), "Etapa órfã", 1,
                Exemplos.HOJE, Exemplos.HOJE, 0, StatusEtapa.NAO_INICIADA);

        assertThatThrownBy(() -> repos.etapas().aplicarRemoto(orfa)).isInstanceOf(PersistenciaException.class);
        assertThat(repos.etapas().contar()).isZero();
    }

    @Test
    @DisplayName("cada registro aplicado fica anotado nos recebimentos; o descartado pelo LWW não")
    void deveRegistrarRecebimentoSoQuandoAplica() {
        ObraDTO local = novaObra();
        ObraDTO nova = remota(Exemplos.id(), "Nova do escritório", AGORA);
        ObraDTO velha = remota(local.id(), "Edição velha", local.atualizadoEm().minusSeconds(60));

        repos.obras().aplicarRemoto(nova);
        repos.obras().aplicarRemoto(velha);

        assertThat(repos.recebimentos().listarDepoisDe(null, 10)).singleElement().satisfies(r -> {
            assertThat(r.getEntidade()).isEqualTo("Obra");
            assertThat(r.getRegistroId()).isEqualTo(nova.id());
            assertThat(r.isExcluido()).isFalse();
            assertThat(r.getRecebidoEm()).isEqualTo(AGORA);
        });
    }

    private static ObraDTO remota(String id, String nome, Instant atualizadoEm) {
        ObraDTO o = Exemplos.obra(nome);
        return new ObraDTO(id, AGORA.minus(Duration.ofDays(1)), atualizadoEm, false, nome, o.endereco(), o.cidade(),
                o.uf(), o.responsavelTecnico(), o.dataInicio(), o.dataPrevistaFim(), o.status());
    }
}
