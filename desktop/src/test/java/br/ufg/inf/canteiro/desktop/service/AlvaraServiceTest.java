package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.SituacaoAlvara;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AlvaraService")
class AlvaraServiceTest extends CenarioDeTeste {

    private AlvaraService service;
    private ObraDTO obra;

    @BeforeEach
    void criarService() {
        service = new AlvaraService(repos, RELOGIO);
        obra = novaObra("Edifício Cerrado");
    }

    private AlvaraDTO formulario(String numero, LocalDate validade) {
        return new AlvaraDTO(null, null, null, false, obra.id(), numero, " Prefeitura de Goiânia ",
                LocalDate.of(2026, 1, 5), validade);
    }

    @Test
    @DisplayName("substituir o alvará mantém o mesmo id (1:1 com a obra)")
    void deveManterIdQuandoSubstituir() {
        AlvaraDTO primeiro = service.salvar(formulario("2026/001", LocalDate.of(2027, 1, 5)));

        AlvaraDTO segundo = service.salvar(formulario("2026/002", LocalDate.of(2028, 1, 5)));

        assertThat(segundo.id()).isEqualTo(primeiro.id());
        assertThat(segundo.orgaoEmissor()).isEqualTo("Prefeitura de Goiânia");
        assertThat(service.buscarDaObra(obra.id())).get().extracting(AlvaraDTO::numero).isEqualTo("2026/002");
    }

    @Test
    @DisplayName("calcula a situação do alvará na data de hoje do relógio")
    void deveCalcularSituacaoQuandoConsultar() {
        assertThat(service.situacao(null)).isEqualTo(SituacaoAlvara.SEM_ALVARA);
        assertThat(service.situacao(formulario("1", HOJE.plusDays(30)))).isEqualTo(SituacaoAlvara.A_VENCER);
        assertThat(service.situacao(formulario("1", HOJE.plusDays(31)))).isEqualTo(SituacaoAlvara.VIGENTE);
        assertThat(service.situacao(formulario("1", HOJE.minusDays(1)))).isEqualTo(SituacaoAlvara.VENCIDO);
    }

    @Test
    @DisplayName("excluir o alvará deixa a obra sem alvará")
    void deveFicarSemAlvaraQuandoExcluir() {
        AlvaraDTO salvo = service.salvar(formulario("2026/001", LocalDate.of(2027, 1, 5)));

        service.excluir(salvo.id());

        assertThat(service.buscarDaObra(obra.id())).isEmpty();
    }
}
