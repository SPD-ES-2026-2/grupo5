package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dominio.TipoOcorrencia;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.orm.Exemplos;
import br.ufg.inf.canteiro.orm.TesteComBanco;
import br.ufg.inf.canteiro.orm.modelo.Etapa;
import br.ufg.inf.canteiro.orm.modelo.Ocorrencia;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static br.ufg.inf.canteiro.orm.Exemplos.AGORA;
import static br.ufg.inf.canteiro.orm.Exemplos.ocorrencia;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepositorioOcorrenciaTest extends TesteComBanco {

    @Test
    @DisplayName("CRUD: inserir, buscar, listar, atualizar e excluir")
    void deveFazerCrudQuandoDadosValidos() {
        EtapaDTO etapa = novaEtapa(novaObra().id(), 1);
        OcorrenciaDTO salva = repos.ocorrencias().inserir(ocorrencia(etapa.id()));

        assertThat(repos.ocorrencias().buscarPorId(salva.id())).contains(salva);
        assertThat(repos.ocorrencias().listar()).containsExactly(salva);

        OcorrenciaDTO alterada = repos.ocorrencias().atualizar(new OcorrenciaDTO(salva.id(), null, null, false,
                etapa.id(), salva.dataHora(), TipoOcorrencia.ACIDENTE, Gravidade.ALTA, "Queda de andaime", 3));
        assertThat(repos.ocorrencias().buscarPorId(salva.id())).contains(alterada);

        repos.ocorrencias().excluir(salva.id());
        assertThat(repos.ocorrencias().listar()).isEmpty();
    }

    @Test
    @DisplayName("listarPorEtapa ordena da mais recente para a mais antiga")
    void deveOrdenarPorDataHoraDecrescenteQuandoListaPorEtapa() {
        EtapaDTO etapa = novaEtapa(novaObra().id(), 1);
        repos.ocorrencias().inserir(ocorrencia(etapa.id(), AGORA.minus(Duration.ofDays(2))));
        repos.ocorrencias().inserir(ocorrencia(etapa.id(), AGORA.minus(Duration.ofHours(1))));
        repos.ocorrencias().inserir(ocorrencia(etapa.id(), AGORA.minus(Duration.ofDays(10))));

        assertThat(repos.ocorrencias().listarPorEtapa(etapa.id())).extracting(OcorrenciaDTO::dataHora)
                .containsExactly(AGORA.minus(Duration.ofHours(1)), AGORA.minus(Duration.ofDays(2)),
                        AGORA.minus(Duration.ofDays(10)));
    }

    @Test
    @DisplayName("listarPorObra junta as ocorrências de todas as etapas da obra, e só delas")
    void deveJuntarEtapasQuandoListaPorObra() {
        ObraDTO obra = novaObra();
        EtapaDTO e1 = novaEtapa(obra.id(), 1);
        EtapaDTO e2 = novaEtapa(obra.id(), 2);
        EtapaDTO deOutraObra = novaEtapa(repos.obras().inserir(Exemplos.obra("Edifício Cerrado")).id(), 1);
        OcorrenciaDTO o1 = repos.ocorrencias().inserir(ocorrencia(e1.id()));
        OcorrenciaDTO o2 = repos.ocorrencias().inserir(ocorrencia(e2.id()));
        repos.ocorrencias().inserir(ocorrencia(deOutraObra.id()));

        assertThat(repos.ocorrencias().listarPorObra(obra.id())).containsExactlyInAnyOrder(o1, o2);
    }

    @Test
    @DisplayName("ForeignCollection de Etapa carrega as ocorrências (1:N)")
    void deveCarregarOcorrenciasQuandoNavegaPelaEtapa() {
        EtapaDTO etapa = novaEtapa(novaObra().id(), 1);
        repos.ocorrencias().inserir(ocorrencia(etapa.id()));

        Etapa entidade = repos.etapas().buscarEntidadePorId(etapa.id()).orElseThrow();

        assertThat(entidade.getOcorrencias()).hasSize(1).extracting(Ocorrencia::getTipo)
                .containsExactly(TipoOcorrencia.CHUVA);
    }

    @Test
    @DisplayName("data/hora no futuro (além da tolerância) lança ValidacaoException")
    void deveRejeitarQuandoDataHoraFutura() {
        EtapaDTO etapa = novaEtapa(novaObra().id(), 1);

        assertThatThrownBy(() -> repos.ocorrencias().inserir(ocorrencia(etapa.id(), AGORA.plus(Duration.ofHours(1)))))
                .isInstanceOfSatisfying(ValidacaoException.class,
                        e -> assertThat(e.getErros()).containsKey("dataHora"));
    }

    @Test
    @DisplayName("etapa inexistente lança EntidadeNaoEncontradaException")
    void deveLancarNaoEncontradaQuandoEtapaNaoExiste() {
        assertThatThrownBy(() -> repos.ocorrencias().inserir(ocorrencia(Exemplos.id())))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
    }
}
