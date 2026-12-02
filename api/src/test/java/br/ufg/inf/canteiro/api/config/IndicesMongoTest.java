package br.ufg.inf.canteiro.api.config;

import br.ufg.inf.canteiro.api.documento.EtapaDocumento;
import br.ufg.inf.canteiro.api.documento.FuncionarioDocumento;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import org.bson.Document;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexDefinition;
import org.springframework.data.mongodb.core.index.IndexOperations;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IndicesMongoTest {

    @Test
    @DisplayName("garantirIndices: cria os únicos parciais (excluido = false) de alvará, etapa e CPF")
    void deveCriarIndicesUnicosParciaisQuandoMongoDisponivel() {
        MongoTemplate mongo = mock(MongoTemplate.class);
        List<IndexDefinition> obras = new ArrayList<>();
        List<IndexDefinition> etapas = new ArrayList<>();
        List<IndexDefinition> funcionarios = new ArrayList<>();
        IndexOperations outras = mock(IndexOperations.class);
        when(mongo.indexOps(any(Class.class))).thenAnswer(inv -> {
            Class<?> tipo = inv.getArgument(0);
            if (tipo == ObraDocumento.class) {
                return operacoes(obras);
            } else if (tipo == EtapaDocumento.class) {
                return operacoes(etapas);
            } else if (tipo == FuncionarioDocumento.class) {
                return operacoes(funcionarios);
            }
            return outras;
        });
        IndicesMongo indices = new IndicesMongo(mongo);

        assertThat(indices.garantirIndices()).isTrue();

        assertThat(indices.isCriados()).isTrue();
        assertUnicoParcial(obras.getFirst(), "ux_obras_alvara_numero", new Document("alvara.excluido", false));
        assertThat(obras.getFirst().getIndexKeys()).containsKey("alvara.numero");
        assertUnicoParcial(etapas.getFirst(), "ux_etapas_obra_ordem", new Document("excluido", false));
        assertThat(etapas.getFirst().getIndexKeys()).containsKeys("obraId", "ordem");
        assertUnicoParcial(funcionarios.getFirst(), "ux_funcionarios_cpf", new Document("excluido", false));
    }

    @Test
    @DisplayName("garantirIndices: MongoDB fora do ar não lança exceção e permite nova tentativa")
    void deveTentarDeNovoQuandoMongoIndisponivel() {
        MongoTemplate mongo = mock(MongoTemplate.class);
        when(mongo.indexOps(any(Class.class))).thenThrow(new IllegalStateException("Mongo fora"));
        IndicesMongo indices = new IndicesMongo(mongo);

        assertThat(indices.garantirIndices()).isFalse();
        assertThat(indices.isCriados()).isFalse();
    }

    private static IndexOperations operacoes(List<IndexDefinition> destino) {
        IndexOperations ops = mock(IndexOperations.class);
        when(ops.createIndex(any(IndexDefinition.class))).thenAnswer(inv -> {
            destino.add(inv.getArgument(0));
            return "ok";
        });
        return ops;
    }

    private static void assertUnicoParcial(IndexDefinition indice, String nome, Document filtro) {
        Document opcoes = indice.getIndexOptions();
        assertThat(opcoes.get("name")).isEqualTo(nome);
        assertThat(opcoes.get("unique")).isEqualTo(true);
        assertThat(opcoes.get("partialFilterExpression", Document.class)).isEqualTo(filtro);
    }
}
