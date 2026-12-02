package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("EtapaService")
class EtapaServiceTest extends CenarioDeTeste {

    private EtapaService service;
    private ObraDTO obra;

    @BeforeEach
    void criarService() {
        service = new EtapaService(repos, RELOGIO);
        obra = novaObra("Edifício Cerrado");
    }

    private EtapaDTO formulario(String id, String nome, int ordem, int percentual, StatusEtapa status) {
        return new EtapaDTO(id, null, null, false, obra.id(), nome, ordem, LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 5, 31), percentual, status);
    }

    @ParameterizedTest(name = "{0}% → {1}")
    @CsvSource({"0, NAO_INICIADA", "1, EM_ANDAMENTO", "99, EM_ANDAMENTO", "100, CONCLUIDA"})
    @DisplayName("deriva o status do percentual ao criar, ignorando o status informado")
    void deveDerivarStatusQuandoCriarEtapa(int percentual, StatusEtapa esperado) {
        EtapaDTO salva = service.salvar(formulario(null, " Fundação ", 1, percentual, StatusEtapa.CONCLUIDA));

        assertThat(salva.status()).isEqualTo(esperado);
        assertThat(salva.nome()).isEqualTo("Fundação");
    }

    @Test
    @DisplayName("recalcula o status quando o percentual muda")
    void deveRecalcularStatusQuandoPercentualMuda() {
        EtapaDTO etapa = service.salvar(formulario(null, "Alvenaria", 1, 0, null));
        assertThat(etapa.status()).isEqualTo(StatusEtapa.NAO_INICIADA);

        EtapaDTO andamento = service.atualizarPercentual(etapa.id(), 40);
        assertThat(andamento.status()).isEqualTo(StatusEtapa.EM_ANDAMENTO);

        EtapaDTO concluida = service.salvar(formulario(etapa.id(), "Alvenaria", 1, 100, StatusEtapa.NAO_INICIADA));
        assertThat(concluida.status()).isEqualTo(StatusEtapa.CONCLUIDA);
        assertThat(service.obter(etapa.id()).status()).isEqualTo(StatusEtapa.CONCLUIDA);
    }

    @Test
    @DisplayName("sugere a próxima ordem livre (maior ordem + 1)")
    void deveSugerirProximaOrdemQuandoHaEtapas() {
        assertThat(service.proximaOrdem(obra.id())).isEqualTo(1);
        service.salvar(formulario(null, "Fundação", 1, 0, null));
        service.salvar(formulario(null, "Estrutura", 4, 0, null));

        assertThat(service.proximaOrdem(obra.id())).isEqualTo(5);
        assertThat(service.listarPorObra(obra.id())).extracting(EtapaDTO::ordem).containsExactly(1, 4);
    }

    @Test
    @DisplayName("recusa ordem repetida na mesma obra")
    void deveRecusarQuandoOrdemRepetida() {
        service.salvar(formulario(null, "Fundação", 1, 0, null));

        assertThatThrownBy(() -> service.salvar(formulario(null, "Estrutura", 1, 0, null)))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("aponta o campo dataFimPrevista quando passa do fim previsto da obra")
    void deveApontarCampoQuandoDataForaDaObra() {
        EtapaDTO dto = new EtapaDTO(null, null, null, false, obra.id(), "Acabamento", 1, LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 12, 31), 0, null);

        assertThatThrownBy(() -> service.salvar(dto)).isInstanceOf(ValidacaoException.class)
                .satisfies(e -> assertThat(((ValidacaoException) e).getErros()).containsKey("dataFimPrevista"));
    }

    @Test
    @DisplayName("exclui a etapa e ela some da lista da obra")
    void deveExcluirQuandoSolicitado() {
        EtapaDTO etapa = service.salvar(formulario(null, "Fundação", 1, 0, null));

        service.excluir(etapa.id());

        assertThat(service.listarPorObra(obra.id())).isEmpty();
        assertThat(service.statusPara(100)).isEqualTo(StatusEtapa.CONCLUIDA);
    }
}
