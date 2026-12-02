package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import br.ufg.inf.canteiro.orm.Exemplos;
import br.ufg.inf.canteiro.orm.TesteComBanco;
import br.ufg.inf.canteiro.orm.modelo.RegistroOutbox;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static br.ufg.inf.canteiro.orm.Exemplos.CPF_1;
import static org.assertj.core.api.Assertions.assertThat;

class ExclusaoCascataTest extends TesteComBanco {

    private ObraDTO obra;
    private EtapaDTO etapa1;
    private EtapaDTO etapa2;
    private OcorrenciaDTO ocorrencia1;
    private ConsumoDTO consumo2;
    private FuncionarioDTO funcionario;
    private MaterialDTO material;
    private ObraDTO outraObra;

    @BeforeEach
    void montarObraCompleta() {
        obra = novaObra();
        repos.alvaras().inserir(Exemplos.alvara(obra.id(), "ALV-1"));
        etapa1 = novaEtapa(obra.id(), 1);
        etapa2 = novaEtapa(obra.id(), 2);
        ocorrencia1 = repos.ocorrencias().inserir(Exemplos.ocorrencia(etapa1.id()));
        material = novoMaterial();
        consumo2 = repos.consumos().inserir(Exemplos.consumo(material.id(), etapa2.id(), "4"));
        funcionario = novoFuncionario(CPF_1);
        repos.alocacoes().inserir(Exemplos.alocacao(funcionario.id(), obra.id(), LocalDate.of(2026, 2, 1), null));
        outraObra = repos.obras().inserir(Exemplos.obra("Edifício Cerrado"));
        novaEtapa(outraObra.id(), 1);
    }

    @Test
    @DisplayName("excluir obra marca alvará, etapas, ocorrências, consumos e alocações")
    void deveExcluirDependentesQuandoExcluiObra() {
        repos.obras().excluir(obra.id());

        assertThat(repos.alvaras().buscarPorObra(obra.id())).isEmpty();
        assertThat(repos.etapas().listarPorObra(obra.id())).isEmpty();
        assertThat(repos.ocorrencias().buscarPorId(ocorrencia1.id())).isEmpty();
        assertThat(repos.consumos().buscarPorId(consumo2.id())).isEmpty();
        assertThat(repos.alocacoes().listarPorObra(obra.id())).isEmpty();
        for (String tabela : List.of("obra", "alvara", "etapa", "ocorrencia", "consumo", "alocacao")) {
            assertThat(sqlCruValor("SELECT count(*) FROM " + tabela + " WHERE excluido = 1")).as(tabela)
                    .isEqualTo(tabela.equals("etapa") ? "2" : "1");
        }
    }

    @Test
    @DisplayName("excluir obra preserva funcionário, material e a outra obra")
    void devePreservarNaoDependentesQuandoExcluiObra() {
        repos.obras().excluir(obra.id());

        assertThat(repos.funcionarios().buscarPorId(funcionario.id())).isPresent();
        assertThat(repos.materiais().buscarPorId(material.id())).isPresent();
        assertThat(repos.obras().listar()).extracting(ObraDTO::id).containsExactly(outraObra.id());
        assertThat(repos.etapas().listarPorObra(outraObra.id())).hasSize(1);
    }

    @Test
    @DisplayName("cada registro excluído em cascata gera seu próprio evento DELETE, o da obra por último")
    void deveGerarUmDeletePorRegistroQuandoExcluiObra() {
        long antes = repos.outbox().contar();

        repos.obras().excluir(obra.id());

        List<RegistroOutbox> todos = repos.outbox().listarTodos();
        List<RegistroOutbox> novos = todos.subList((int) antes, todos.size());
        assertThat(novos).allMatch(r -> r.getOperacao() == TipoOperacao.DELETE);
        assertThat(novos).extracting(RegistroOutbox::getEntidade).containsExactlyInAnyOrder(
                NomesEntidade.ALVARA, NomesEntidade.ETAPA, NomesEntidade.ETAPA, NomesEntidade.OCORRENCIA,
                NomesEntidade.CONSUMO, NomesEntidade.ALOCACAO, NomesEntidade.OBRA);
        assertThat(novos.get(novos.size() - 1).getEntidade()).isEqualTo(NomesEntidade.OBRA);
        assertThat(novos).extracting(RegistroOutbox::evento).extracting(EventoSincronizacao::dados)
                .allMatch(dto -> dto.excluido());
    }

    @Test
    @DisplayName("excluir etapa exclui só as ocorrências e consumos dela")
    void deveExcluirSoDependentesDaEtapaQuandoExcluiEtapa() {
        repos.etapas().excluir(etapa2.id());

        assertThat(repos.consumos().buscarPorId(consumo2.id())).isEmpty();
        assertThat(repos.ocorrencias().buscarPorId(ocorrencia1.id())).isPresent();
        assertThat(repos.etapas().listarPorObra(obra.id())).containsExactly(etapa1);
        assertThat(repos.obras().buscarPorId(obra.id())).isPresent();
    }
}
