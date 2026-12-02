package br.ufg.inf.canteiro.api.config;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.documento.ConsumoDocumento;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;
import org.springframework.data.mongodb.core.convert.NoOpDbRefResolver;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Confere o formato gravado no MongoDB sem precisar de um servidor: usa o mesmo conversor do Spring Data.
 */
class MapeamentoMongoTest {

    private MappingMongoConverter conversor;

    @BeforeEach
    void preparar() {
        MongoCustomConversions conversoes = new MongoConfig().mongoCustomConversions();
        MongoMappingContext contexto = new MongoMappingContext();
        contexto.setSimpleTypeHolder(conversoes.getSimpleTypeHolder());
        contexto.afterPropertiesSet();
        conversor = new MappingMongoConverter(NoOpDbRefResolver.INSTANCE, contexto);
        conversor.setCustomConversions(conversoes);
        conversor.afterPropertiesSet();
    }

    @Test
    @DisplayName("obra: _id é o UUID do domínio e o alvará fica embutido com o campo 'id' (não '_id')")
    void deveEmbutirAlvaraComCampoIdQuandoGravaObra() {
        ObraDocumento obra = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
        obra.setAlvara(Exemplos.alvaraEmbutido(false));

        Document bson = new Document();
        conversor.write(obra, bson);

        assertThat(bson.get("_id")).isEqualTo(obra.getId());
        assertThat(bson.get("status")).isEqualTo("EM_ANDAMENTO");
        Document alvara = bson.get("alvara", Document.class);
        assertThat(alvara).containsEntry("id", obra.getAlvara().getId())
                .containsEntry("numero", "ALV-2026/0042")
                .containsEntry("excluido", false)
                .doesNotContainKey("_id");
    }

    @Test
    @DisplayName("obra: leitura do BSON reconstrói o alvará embutido")
    void deveLerAlvaraEmbutidoQuandoLeObra() {
        ObraDocumento obra = Exemplos.obraDoc(StatusObra.PLANEJADA);
        obra.setAlvara(Exemplos.alvaraEmbutido(true));
        Document bson = new Document();
        conversor.write(obra, bson);

        ObraDocumento lido = conversor.read(ObraDocumento.class, bson);

        assertThat(lido.getAlvara().getId()).isEqualTo(obra.getAlvara().getId());
        assertThat(lido.getAlvara().isExcluido()).isTrue();
        assertThat(lido.getDataInicio()).isEqualTo(obra.getDataInicio());
    }

    @Test
    @DisplayName("consumo: quantidade e custo são gravados como Decimal128, preservando a escala")
    void deveGravarDecimal128QuandoGravaConsumo() {
        ConsumoDocumento consumo = Exemplos.consumoDoc(Exemplos.id(), Exemplos.id(), "12.500", "35.90");

        Document bson = new Document();
        conversor.write(consumo, bson);

        assertThat(bson.get("quantidade")).isEqualTo(new Decimal128(new BigDecimal("12.500")));
        assertThat(bson.get("custoUnitarioNaData")).isEqualTo(new Decimal128(new BigDecimal("35.90")));
        ConsumoDocumento lido = conversor.read(ConsumoDocumento.class, bson);
        assertThat(lido.getQuantidade()).hasToString("12.500");
    }
}
