package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("MaterialService")
class MaterialServiceTest extends CenarioDeTeste {

    private MaterialService service;

    @BeforeEach
    void criarService() {
        service = new MaterialService(repos);
    }

    private static MaterialDTO formulario(String id, String nome, Unidade unidade, String custo) {
        return new MaterialDTO(id, null, null, false, nome, unidade, new BigDecimal(custo));
    }

    @Test
    @DisplayName("cria, atualiza e busca materiais por trecho do nome")
    void deveCriarAtualizarEBuscarQuandoSalvar() {
        MaterialDTO cimento = service.salvar(formulario(null, " Cimento CP-II ", Unidade.SACO, "35.90"));
        service.salvar(formulario(null, "Areia média", Unidade.M3, "120"));

        service.salvar(formulario(cimento.id(), "Cimento CP-II", Unidade.SACO, "38.50"));

        assertThat(service.obter(cimento.id()).custoUnitario()).isEqualByComparingTo("38.50");
        assertThat(service.obter(cimento.id()).nome()).isEqualTo("Cimento CP-II");
        assertThat(service.listar("cim")).extracting(MaterialDTO::nome).containsExactly("Cimento CP-II");
        assertThat(service.listar(null)).hasSize(2);
    }

    @Test
    @DisplayName("recusa nome repetido com a mesma unidade")
    void deveRecusarQuandoNomeEUnidadeRepetidos() {
        service.salvar(formulario(null, "Cimento CP-II", Unidade.SACO, "35.90"));

        assertThatThrownBy(() -> service.salvar(formulario(null, "cimento cp-ii", Unidade.SACO, "30")))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("recusa excluir material com consumo lançado")
    void deveRecusarExclusaoQuandoHaConsumo() {
        MaterialDTO cimento = service.salvar(formulario(null, "Cimento CP-II", Unidade.SACO, "35.90"));
        ObraDTO obra = novaObra("Edifício Cerrado");
        repos.consumos().inserir(new ConsumoDTO(null, null, null, false, cimento.id(),
                novaEtapa(obra.id(), 1, 0).id(), HOJE, BigDecimal.ONE, null));

        assertThatThrownBy(() -> service.excluir(cimento.id())).isInstanceOf(RegraDeNegocioException.class);
    }
}
