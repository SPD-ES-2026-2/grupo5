package br.ufg.inf.canteiro.odm;

import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConversorDocumentosTest {

    @Test
    @DisplayName("ida e volta DTO → documento → DTO preserva todas as entidades")
    void devePreservarDadosQuandoIdaEVolta() {
        for (RegistroSincronizavel dto : Exemplos.umDeCada()) {
            if (dto instanceof AlvaraDTO alvara) {
                assertThat(ConversorDocumentos.alvaraDeEmbutido(ConversorDocumentos.paraAlvaraEmbutido(alvara),
                        alvara.obraId())).isEqualTo(alvara);
            } else {
                assertThat(ConversorDocumentos.paraDTO(ConversorDocumentos.paraDocumento(dto), dto.getClass()))
                        .isEqualTo(dto);
            }
        }
    }

    @Test
    @DisplayName("usa _id, datas BSON, nome do enum e omite campos nulos, como o Spring Data")
    void deveGerarFormatoDaApiQuandoConverteObra() {
        ObraDTO obra = Exemplos.obra();
        ObraDTO semResponsavel = new ObraDTO(obra.id(), obra.criadoEm(), obra.atualizadoEm(), false, obra.nome(),
                obra.endereco(), obra.cidade(), obra.uf(), null, obra.dataInicio(), obra.dataPrevistaFim(),
                obra.status());

        Document documento = ConversorDocumentos.paraDocumento(semResponsavel);

        assertThat(documento.getString("_id")).isEqualTo(obra.id());
        assertThat(documento).doesNotContainKeys("id", "responsavelTecnico");
        assertThat(documento.get("atualizadoEm")).isEqualTo(Date.from(Exemplos.AGORA));
        assertThat(documento.get("dataInicio")).isEqualTo(Date.from(obra.dataInicio().atStartOfDay()
                .toInstant(java.time.ZoneOffset.UTC)));
        assertThat(documento.get("status")).isEqualTo("EM_ANDAMENTO");
        assertThat(documento.getBoolean("excluido")).isFalse();
    }

    @Test
    @DisplayName("valores decimais viram Decimal128 sem perder casas")
    void deveUsarDecimal128QuandoBigDecimal() {
        ConsumoDTO consumo = (ConsumoDTO) Exemplos.umDeCada().get(7);

        Document documento = ConversorDocumentos.paraDocumento(consumo);

        assertThat(documento.get("quantidade")).isEqualTo(new Decimal128(new BigDecimal("10.500")));
        assertThat(ConversorDocumentos.paraDTO(documento, ConsumoDTO.class).quantidade()).isEqualByComparingTo("10.5")
                .hasScaleOf(3);
    }

    @Test
    @DisplayName("o alvará embutido usa id (não _id) e não repete o obraId")
    void deveOmitirObraIdQuandoAlvaraEmbutido() {
        AlvaraDTO alvara = Exemplos.alvara(Exemplos.id(), Exemplos.AGORA);

        Document embutido = ConversorDocumentos.paraAlvaraEmbutido(alvara);

        assertThat(embutido.getString("id")).isEqualTo(alvara.id());
        assertThat(embutido).doesNotContainKeys("_id", "obraId");
    }

    @Test
    @DisplayName("campos ausentes no documento viram nulo, zero ou falso; decimal em texto também é aceito")
    void deveUsarValoresPadraoQuandoCamposAusentes() {
        Document parcial = new Document("_id", "f-1").append("nome", "Maria").append("cpf", "52998224725")
                .append("funcao", "SERVENTE");

        FuncionarioDTO funcionario = ConversorDocumentos.paraDTO(parcial, FuncionarioDTO.class);

        assertThat(funcionario.telefone()).isNull();
        assertThat(funcionario.ativo()).isFalse();
        assertThat(ConversorDocumentos.paraBson(null)).isNull();
        Document comTexto = new Document("_id", "c-1").append("quantidade", "2.50").append("data", null);
        assertThat(ConversorDocumentos.paraDTO(comTexto, ConsumoDTO.class).quantidade()).isEqualByComparingTo("2.5");
    }

    @Test
    @DisplayName("cada entidade com documento próprio tem a sua coleção; o alvará não")
    void deveMapearColecoesQuandoEntidadeTemDocumento() {
        assertThat(Colecoes.de(NomesEntidade.OBRA)).isEqualTo("obras");
        assertThat(Colecoes.de(NomesEntidade.CONSUMO)).isEqualTo("consumos");
        assertThat(Colecoes.de(NomesEntidade.MATERIAL)).isEqualTo("materiais");
        assertThatThrownBy(() -> Colecoes.de(NomesEntidade.ALVARA)).isInstanceOf(IllegalArgumentException.class);
    }
}
