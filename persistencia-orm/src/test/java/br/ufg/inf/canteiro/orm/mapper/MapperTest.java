package br.ufg.inf.canteiro.orm.mapper;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dominio.TipoOcorrencia;
import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.orm.Exemplos;
import br.ufg.inf.canteiro.orm.modelo.Alocacao;
import br.ufg.inf.canteiro.orm.modelo.Alvara;
import br.ufg.inf.canteiro.orm.modelo.Consumo;
import br.ufg.inf.canteiro.orm.modelo.Etapa;
import br.ufg.inf.canteiro.orm.modelo.Funcionario;
import br.ufg.inf.canteiro.orm.modelo.Material;
import br.ufg.inf.canteiro.orm.modelo.Obra;
import br.ufg.inf.canteiro.orm.modelo.Ocorrencia;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ida e volta entidade → DTO → entidade (e DTO → entidade → DTO) preserva todos os campos.
 */
class MapperTest {

    private static final Instant CRIADO = Instant.parse("2026-11-30T10:15:30.123Z");
    private static final Instant ATUALIZADO = Instant.parse("2026-12-01T08:00:00.456Z");
    private static final LocalDate DATA = LocalDate.of(2026, 3, 15);

    @Test
    @DisplayName("Obra: ida e volta preserva todos os campos")
    void devePreservarCamposQuandoConverteObra() {
        Obra e = new Obra();
        preencherBase(e);
        e.setNome("Residencial Ipê");
        e.setEndereco("Rua 10");
        e.setCidade("Goiânia");
        e.setUf("GO");
        e.setResponsavelTecnico("Eng. Ana");
        e.setDataInicio(DATA);
        e.setDataPrevistaFim(DATA.plusYears(1));
        e.setStatus(StatusObra.PARALISADA);

        ObraDTO dto = ObraMapper.paraDTO(e);

        assertThat(ObraMapper.paraEntidade(dto)).usingRecursiveComparison().isEqualTo(e);
        assertThat(ObraMapper.paraDTO(ObraMapper.paraEntidade(dto))).isEqualTo(dto);
        assertThat(dto.excluido()).isTrue();
        assertThat(dto.responsavelTecnico()).isEqualTo("Eng. Ana");
    }

    @Test
    @DisplayName("Alvara: ida e volta preserva campos e a referência à obra")
    void devePreservarCamposQuandoConverteAlvara() {
        AlvaraDTO dto = new AlvaraDTO(Exemplos.id(), CRIADO, ATUALIZADO, false, Exemplos.id(), "ALV-1", "SEPLANH",
                DATA, DATA.plusYears(2));

        Alvara e = AlvaraMapper.paraEntidade(dto);

        assertThat(e.getObra().getId()).isEqualTo(dto.obraId());
        assertThat(AlvaraMapper.paraDTO(e)).isEqualTo(dto);
        assertThat(AlvaraMapper.paraEntidade(AlvaraMapper.paraDTO(e))).usingRecursiveComparison().isEqualTo(e);
    }

    @Test
    @DisplayName("Etapa: ida e volta preserva campos e a referência à obra")
    void devePreservarCamposQuandoConverteEtapa() {
        EtapaDTO dto = new EtapaDTO(Exemplos.id(), CRIADO, ATUALIZADO, false, Exemplos.id(), "Fundação", 2, DATA,
                DATA.plusDays(30), 55, StatusEtapa.EM_ANDAMENTO);

        Etapa e = EtapaMapper.paraEntidade(dto);

        assertThat(e.getObraId()).isEqualTo(dto.obraId());
        assertThat(EtapaMapper.paraDTO(e)).isEqualTo(dto);
        assertThat(EtapaMapper.paraEntidade(EtapaMapper.paraDTO(e))).usingRecursiveComparison().isEqualTo(e);
    }

    @Test
    @DisplayName("Ocorrencia: ida e volta preserva campos e a referência à etapa")
    void devePreservarCamposQuandoConverteOcorrencia() {
        OcorrenciaDTO dto = new OcorrenciaDTO(Exemplos.id(), CRIADO, ATUALIZADO, true, Exemplos.id(),
                Instant.parse("2026-11-29T17:20:00.987654321Z"), TipoOcorrencia.ACIDENTE, Gravidade.ALTA,
                "Queda de material", 4);

        Ocorrencia e = OcorrenciaMapper.paraEntidade(dto);

        assertThat(e.getEtapaId()).isEqualTo(dto.etapaId());
        assertThat(OcorrenciaMapper.paraDTO(e)).isEqualTo(dto);
        assertThat(OcorrenciaMapper.paraEntidade(OcorrenciaMapper.paraDTO(e))).usingRecursiveComparison()
                .isEqualTo(e);
    }

    @Test
    @DisplayName("Funcionario: ida e volta preserva campos")
    void devePreservarCamposQuandoConverteFuncionario() {
        FuncionarioDTO dto = new FuncionarioDTO(Exemplos.id(), CRIADO, ATUALIZADO, false, "Maria", Exemplos.CPF_2,
                Funcao.ELETRICISTA, null, false);

        Funcionario e = FuncionarioMapper.paraEntidade(dto);

        assertThat(e.isAtivo()).isFalse();
        assertThat(FuncionarioMapper.paraDTO(e)).isEqualTo(dto);
        assertThat(FuncionarioMapper.paraEntidade(FuncionarioMapper.paraDTO(e))).usingRecursiveComparison()
                .isEqualTo(e);
    }

    @Test
    @DisplayName("Alocacao: ida e volta preserva campos e as duas referências")
    void devePreservarCamposQuandoConverteAlocacao() {
        AlocacaoDTO dto = new AlocacaoDTO(Exemplos.id(), CRIADO, ATUALIZADO, false, Exemplos.id(), Exemplos.id(),
                Funcao.CARPINTEIRO, DATA, null);

        Alocacao e = AlocacaoMapper.paraEntidade(dto);

        assertThat(e.getFuncionarioId()).isEqualTo(dto.funcionarioId());
        assertThat(e.getObraId()).isEqualTo(dto.obraId());
        assertThat(AlocacaoMapper.paraDTO(e)).isEqualTo(dto);
        assertThat(AlocacaoMapper.paraEntidade(AlocacaoMapper.paraDTO(e))).usingRecursiveComparison().isEqualTo(e);
    }

    @Test
    @DisplayName("Material: ida e volta preserva campos e a escala do custo")
    void devePreservarCamposQuandoConverteMaterial() {
        MaterialDTO dto = new MaterialDTO(Exemplos.id(), CRIADO, ATUALIZADO, false, "Cimento", Unidade.SACO,
                new BigDecimal("35.90"));

        Material e = MaterialMapper.paraEntidade(dto);

        assertThat(MaterialMapper.paraDTO(e)).isEqualTo(dto);
        assertThat(MaterialMapper.paraDTO(e).custoUnitario()).hasScaleOf(2);
        assertThat(MaterialMapper.paraEntidade(MaterialMapper.paraDTO(e))).usingRecursiveComparison().isEqualTo(e);
    }

    @Test
    @DisplayName("Consumo: ida e volta preserva campos e as duas referências")
    void devePreservarCamposQuandoConverteConsumo() {
        ConsumoDTO dto = new ConsumoDTO(Exemplos.id(), CRIADO, ATUALIZADO, false, Exemplos.id(), Exemplos.id(), DATA,
                new BigDecimal("12.500"), new BigDecimal("35.90"));

        Consumo e = ConsumoMapper.paraEntidade(dto);

        assertThat(e.getMaterialId()).isEqualTo(dto.materialId());
        assertThat(e.getEtapaId()).isEqualTo(dto.etapaId());
        assertThat(ConsumoMapper.paraDTO(e)).isEqualTo(dto);
        assertThat(ConsumoMapper.paraEntidade(ConsumoMapper.paraDTO(e))).usingRecursiveComparison().isEqualTo(e);
    }

    @Test
    @DisplayName("referência nula vira chave estrangeira nula, e vice-versa")
    void deveManterNuloQuandoReferenciaAusente() {
        EtapaDTO semObra = new EtapaDTO(null, null, null, false, null, "Fundação", 1, DATA, DATA, 0, null);

        Etapa e = EtapaMapper.paraEntidade(semObra);

        assertThat(e.getObra()).isNull();
        assertThat(EtapaMapper.paraDTO(e).obraId()).isNull();
    }

    private static void preencherBase(br.ufg.inf.canteiro.orm.modelo.EntidadeBase e) {
        e.setId(Exemplos.id());
        e.setCriadoEm(CRIADO);
        e.setAtualizadoEm(ATUALIZADO);
        e.setExcluido(true);
    }
}
