package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.orm.Exemplos;
import br.ufg.inf.canteiro.orm.TesteComBanco;
import br.ufg.inf.canteiro.orm.mapper.EtapaMapper;
import br.ufg.inf.canteiro.orm.modelo.Etapa;
import br.ufg.inf.canteiro.orm.modelo.Obra;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static br.ufg.inf.canteiro.orm.Exemplos.AGORA;
import static br.ufg.inf.canteiro.orm.Exemplos.comPercentual;
import static br.ufg.inf.canteiro.orm.Exemplos.etapa;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepositorioEtapaTest extends TesteComBanco {

    @Test
    @DisplayName("CRUD: inserir, buscar, listar, atualizar e excluir")
    void deveFazerCrudQuandoDadosValidos() {
        ObraDTO obra = novaObra();
        EtapaDTO salva = repos.etapas().inserir(etapa(obra.id(), 1, 0));

        assertThat(repos.etapas().buscarPorId(salva.id())).contains(salva);
        assertThat(repos.etapas().listar()).containsExactly(salva);

        EtapaDTO alterada = repos.etapas().atualizar(comPercentual(salva, 30));
        assertThat(repos.etapas().buscarPorId(salva.id())).contains(alterada);

        repos.etapas().excluir(salva.id());
        assertThat(repos.etapas().listar()).isEmpty();
        assertThat(repos.etapas().buscarPorId(salva.id())).isEmpty();
    }

    @Test
    @DisplayName("listarPorObra devolve as etapas ativas em ordem crescente")
    void deveOrdenarPorOrdemQuandoListaPorObra() {
        ObraDTO obra = novaObra();
        ObraDTO outra = repos.obras().inserir(Exemplos.obra("Edifício Cerrado"));
        novaEtapa(obra.id(), 3);
        novaEtapa(obra.id(), 1);
        EtapaDTO excluida = novaEtapa(obra.id(), 4);
        novaEtapa(obra.id(), 2);
        novaEtapa(outra.id(), 1);
        repos.etapas().excluir(excluida.id());

        assertThat(repos.etapas().listarPorObra(obra.id())).extracting(EtapaDTO::ordem).containsExactly(1, 2, 3);
    }

    @Test
    @DisplayName("ForeignCollection de Obra carrega as etapas (1:N)")
    void deveCarregarEtapasQuandoNavegaPelaObra() {
        ObraDTO obra = novaObra();
        novaEtapa(obra.id(), 1);
        novaEtapa(obra.id(), 2);

        Obra entidade = repos.obras().buscarEntidadePorId(obra.id()).orElseThrow();

        assertThat(entidade.getEtapas()).hasSize(2).extracting(Etapa::getNome)
                .containsExactlyInAnyOrder("Etapa 1", "Etapa 2");
        assertThat(entidade.getEtapas()).allMatch(e -> obra.id().equals(e.getObraId()));
    }

    @Test
    @DisplayName("o status é sempre derivado do percentual, ignorando o recebido")
    void deveDerivarStatusQuandoGrava() {
        ObraDTO obra = novaObra();
        EtapaDTO e = etapa(obra.id(), 1, 40);
        EtapaDTO comStatusErrado = new EtapaDTO(null, null, null, false, e.obraId(), e.nome(), e.ordem(),
                e.dataInicioPrevista(), e.dataFimPrevista(), 40, StatusEtapa.CONCLUIDA);

        EtapaDTO salva = repos.etapas().inserir(comStatusErrado);
        EtapaDTO concluida = repos.etapas().atualizar(comPercentual(salva, 100));
        EtapaDTO zerada = repos.etapas().atualizar(comPercentual(concluida, 0));

        assertThat(salva.status()).isEqualTo(StatusEtapa.EM_ANDAMENTO);
        assertThat(concluida.status()).isEqualTo(StatusEtapa.CONCLUIDA);
        assertThat(zerada.status()).isEqualTo(StatusEtapa.NAO_INICIADA);
    }

    @Test
    @DisplayName("ordem repetida na mesma obra é rejeitada; de etapa excluída, aceita")
    void deveRejeitarOrdemRepetidaQuandoOutraEtapaAtivaUsa() {
        ObraDTO obra = novaObra();
        EtapaDTO primeira = novaEtapa(obra.id(), 1);

        assertThatThrownBy(() -> novaEtapa(obra.id(), 1)).isInstanceOf(RegraDeNegocioException.class);

        repos.etapas().excluir(primeira.id());
        assertThat(novaEtapa(obra.id(), 1).ordem()).isEqualTo(1);
    }

    @Test
    @DisplayName("o índice parcial ux_etapa_obra_ordem barra ordem repetida gravada direto")
    void deveRecusarNoIndiceQuandoOrdemRepetidaGravadaDireto() throws Exception {
        ObraDTO obra = novaObra();
        novaEtapa(obra.id(), 1);
        EtapaDTO e = etapa(obra.id(), 1, 0);
        Etapa duplicada = EtapaMapper.paraEntidade(new EtapaDTO(Exemplos.id(), AGORA, AGORA, false, e.obraId(),
                e.nome(), 1, e.dataInicioPrevista(), e.dataFimPrevista(), 0, StatusEtapa.NAO_INICIADA));

        assertThatThrownBy(() -> banco.dao(Etapa.class).create(duplicada))
                .hasStackTraceContaining("UNIQUE constraint failed");
    }

    @Test
    @DisplayName("datas fora do período da obra lançam ValidacaoException")
    void deveRejeitarQuandoDatasForaDaObra() {
        ObraDTO obra = novaObra();
        EtapaDTO e = etapa(obra.id(), 1, 0);
        EtapaDTO foraDaObra = new EtapaDTO(null, null, null, false, e.obraId(), e.nome(), 1,
                LocalDate.of(2025, 12, 1), LocalDate.of(2027, 12, 31), 0, null);

        assertThatThrownBy(() -> repos.etapas().inserir(foraDaObra))
                .isInstanceOfSatisfying(ValidacaoException.class,
                        ex -> assertThat(ex.getErros()).containsKeys("dataInicioPrevista", "dataFimPrevista"));
    }

    @Test
    @DisplayName("obra inexistente lança EntidadeNaoEncontradaException")
    void deveLancarNaoEncontradaQuandoObraNaoExiste() {
        assertThatThrownBy(() -> repos.etapas().inserir(etapa(Exemplos.id(), 1, 0)))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
    }
}
