package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.Exemplos;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegrasOcorrenciaFuncionarioMaterialTest {

    @Nested
    @DisplayName("Ocorrência")
    class Ocorrencia {

        private OcorrenciaDTO com(TipoOcorrencia tipo, Gravidade gravidade, Duration desdeAgora, int impacto) {
            OcorrenciaDTO o = Exemplos.ocorrencia(Exemplos.id(), 0);
            return new OcorrenciaDTO(o.id(), null, null, false, o.etapaId(), Exemplos.AGORA.plus(desdeAgora), tipo,
                    gravidade, o.descricao(), impacto);
        }

        @Test
        @DisplayName("acidente exige gravidade média ou alta")
        void deveRejeitarQuandoAcidenteComGravidadeBaixa() {
            assertThatThrownBy(() -> RegrasOcorrencia.validar(
                    com(TipoOcorrencia.ACIDENTE, Gravidade.BAIXA, Duration.ZERO, 0), Exemplos.AGORA))
                    .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                            .containsOnlyKeys("gravidade"));
            assertThatCode(() -> RegrasOcorrencia.validar(
                    com(TipoOcorrencia.ACIDENTE, Gravidade.ALTA, Duration.ZERO, 0), Exemplos.AGORA))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("tolera até 5 minutos no futuro, não mais")
        void deveAplicarToleranciaQuandoDataHoraFutura() {
            assertThatCode(() -> RegrasOcorrencia.validar(
                    com(TipoOcorrencia.CHUVA, Gravidade.BAIXA, Duration.ofMinutes(5), 0), Exemplos.AGORA))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> RegrasOcorrencia.validar(
                    com(TipoOcorrencia.CHUVA, Gravidade.BAIXA, Duration.ofMinutes(6), -1), Exemplos.AGORA))
                    .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                            .containsOnlyKeys("dataHora", "impactoDias"));
        }
    }

    @Nested
    @DisplayName("Funcionário")
    class Funcionario {

        private FuncionarioDTO com(String cpf, String telefone) {
            return new FuncionarioDTO(null, null, null, false, "Maria Lima", cpf, Funcao.SERVENTE, telefone, true);
        }

        @Test
        @DisplayName("aceita CPF só com dígitos e telefone opcional")
        void deveAceitarQuandoCpfSemMascara() {
            assertThatCode(() -> RegrasFuncionario.validar(com("52998224725", null))).doesNotThrowAnyException();
            assertThatCode(() -> RegrasFuncionario.validar(com("52998224725", "6232221100"))).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("rejeita CPF com máscara, CPF inválido e telefone fora do formato")
        void deveRejeitarQuandoCpfOuTelefoneInvalidos() {
            assertThatThrownBy(() -> RegrasFuncionario.validar(com("529.982.247-25", "123")))
                    .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                            .containsOnlyKeys("cpf", "telefone"));
            assertThatThrownBy(() -> RegrasFuncionario.validar(com("52998224724", null)))
                    .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros().get("cpf"))
                            .isEqualTo("CPF inválido"));
        }
    }

    @Nested
    @DisplayName("Material")
    class Material {

        @Test
        @DisplayName("chave de unicidade ignora caixa e espaços")
        void deveNormalizarQuandoMontaChave() {
            assertThat(RegrasMaterial.chaveUnicidade("  Cimento   CP-II ", Unidade.SACO))
                    .isEqualTo(RegrasMaterial.chaveUnicidade("cimento cp-ii", Unidade.SACO))
                    .isEqualTo("cimento cp-ii|SACO");
        }

        @Test
        @DisplayName("mesmo nome com outra unidade é permitido; mesmo nome e unidade não")
        void deveVerificarUnicidadeQuandoHaMateriais() {
            MaterialDTO existente = Exemplos.material("Cimento CP-II", Unidade.SACO, "35.90");
            List<MaterialDTO> existentes = List.of(existente);

            assertThatThrownBy(() -> RegrasMaterial.validarUnicidade(
                    Exemplos.material("cimento cp-ii", Unidade.SACO, "36.00"), existentes))
                    .isInstanceOf(RegraDeNegocioException.class);
            assertThatCode(() -> RegrasMaterial.validarUnicidade(
                    Exemplos.material("Cimento CP-II", Unidade.KG, "0.80"), existentes))
                    .doesNotThrowAnyException();
            assertThatCode(() -> RegrasMaterial.validarUnicidade(existente, existentes))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("rejeita custo negativo e com mais de 2 casas")
        void deveRejeitarQuandoCustoInvalido() {
            MaterialDTO negativo = new MaterialDTO(null, null, null, false, "Areia", Unidade.M3, new BigDecimal("-1"));
            MaterialDTO escala = new MaterialDTO(null, null, null, false, "Areia", Unidade.M3, new BigDecimal("1.001"));

            assertThatThrownBy(() -> RegrasMaterial.validar(negativo)).isInstanceOf(ValidacaoException.class);
            assertThatThrownBy(() -> RegrasMaterial.validar(escala)).isInstanceOf(ValidacaoException.class);
            assertThatCode(() -> RegrasMaterial.validar(new MaterialDTO(null, null, null, false, "Areia", Unidade.M3,
                    new BigDecimal("120.50")))).doesNotThrowAnyException();
        }
    }
}
