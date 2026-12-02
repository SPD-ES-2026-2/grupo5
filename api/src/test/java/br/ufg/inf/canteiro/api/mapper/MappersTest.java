package br.ufg.inf.canteiro.api.mapper;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.documento.AlocacaoDocumento;
import br.ufg.inf.canteiro.api.documento.AlvaraEmbutido;
import br.ufg.inf.canteiro.api.documento.ConsumoDocumento;
import br.ufg.inf.canteiro.api.documento.EtapaDocumento;
import br.ufg.inf.canteiro.api.documento.FuncionarioDocumento;
import br.ufg.inf.canteiro.api.documento.MaterialDocumento;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.api.documento.OcorrenciaDocumento;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class MappersTest {

    @Test
    @DisplayName("ObraMapper: documento → DTO → documento preserva todos os campos (sem o alvará)")
    void deveConverterObraIdaEVoltaQuandoCamposPreenchidos() {
        ObraDocumento doc = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
        doc.setAlvara(Exemplos.alvaraEmbutido(false));

        ObraDTO dto = ObraMapper.paraDTO(doc);
        ObraDocumento volta = ObraMapper.paraDocumento(dto);

        assertThat(dto.id()).isEqualTo(doc.getId());
        assertThat(dto.status()).isEqualTo(StatusObra.EM_ANDAMENTO);
        assertThat(dto.criadoEm()).isEqualTo(Exemplos.ANTES);
        assertThat(volta).usingRecursiveComparison().ignoringFields("alvara").isEqualTo(doc);
        assertThat(volta.getAlvara()).isNull();
    }

    @Test
    @DisplayName("AlvaraMapper: subdocumento embutido ↔ DTO usa o id da obra como obraId")
    void deveConverterAlvaraEmbutidoQuandoRecebeObraId() {
        AlvaraEmbutido alvara = Exemplos.alvaraEmbutido(true);
        String obraId = Exemplos.id();

        AlvaraDTO dto = AlvaraMapper.paraDTO(alvara, obraId);
        AlvaraEmbutido volta = AlvaraMapper.paraEmbutido(dto);

        assertThat(dto.obraId()).isEqualTo(obraId);
        assertThat(dto.id()).isEqualTo(alvara.getId());
        assertThat(dto.excluido()).isTrue();
        assertThat(dto.numero()).isEqualTo("ALV-2026/0042");
        assertThat(volta).usingRecursiveComparison().isEqualTo(alvara);
    }

    @Test
    @DisplayName("Mappers de etapa, ocorrência, funcionário, alocação, material e consumo fazem ida e volta")
    void deveConverterDemaisEntidadesIdaEVolta() {
        String obraId = Exemplos.id();
        EtapaDocumento etapa = Exemplos.etapaDoc(obraId, 3, 55);
        OcorrenciaDocumento ocorrencia = Exemplos.ocorrenciaDoc(etapa.getId(), 2);
        FuncionarioDocumento funcionario = Exemplos.funcionarioDoc(true);
        AlocacaoDocumento alocacao = Exemplos.alocacaoDoc(funcionario.getId(), obraId, LocalDate.of(2026, 2, 1),
                LocalDate.of(2026, 8, 31));
        MaterialDocumento material = Exemplos.materialDoc("Vergalhão CA-50 10 mm", Unidade.KG, "8.75");
        ConsumoDocumento consumo = Exemplos.consumoDoc(material.getId(), etapa.getId(), "125.500", "8.75");
        consumo.setExcluido(true);

        assertThat(EtapaMapper.paraDocumento(EtapaMapper.paraDTO(etapa))).usingRecursiveComparison()
                .isEqualTo(etapa);
        assertThat(OcorrenciaMapper.paraDocumento(OcorrenciaMapper.paraDTO(ocorrencia))).usingRecursiveComparison()
                .isEqualTo(ocorrencia);
        assertThat(FuncionarioMapper.paraDocumento(FuncionarioMapper.paraDTO(funcionario)))
                .usingRecursiveComparison().isEqualTo(funcionario);
        assertThat(AlocacaoMapper.paraDocumento(AlocacaoMapper.paraDTO(alocacao))).usingRecursiveComparison()
                .isEqualTo(alocacao);
        assertThat(MaterialMapper.paraDocumento(MaterialMapper.paraDTO(material))).usingRecursiveComparison()
                .isEqualTo(material);
        assertThat(ConsumoMapper.paraDocumento(ConsumoMapper.paraDTO(consumo))).usingRecursiveComparison()
                .isEqualTo(consumo);
        assertThat(ConsumoMapper.paraDTO(consumo).quantidade()).hasToString("125.500");
    }
}
