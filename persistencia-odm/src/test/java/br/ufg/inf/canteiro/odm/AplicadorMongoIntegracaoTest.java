package br.ufg.inf.canteiro.odm;

import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import br.ufg.inf.canteiro.comum.sincronizacao.FalhaAplicacaoException;
import br.ufg.inf.canteiro.comum.sincronizacao.ResultadoAplicacao;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import org.bson.Document;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.mongodb.MongoDBContainer;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@link AplicadorMongo} com MongoDB real (Testcontainers). Roda só com {@code mvn -Pintegracao verify}.
 */
@Tag("integracao")
class AplicadorMongoIntegracaoTest {

    private static MongoDBContainer mongoContainer;
    private static MongoClient cliente;
    private MongoDatabase banco;
    private AplicadorMongo aplicador;

    @BeforeAll
    static void subir() {
        mongoContainer = new MongoDBContainer("mongo:7");
        mongoContainer.start();
        cliente = MongoClients.create(mongoContainer.getConnectionString());
    }

    @AfterAll
    static void derrubar() {
        cliente.close();
        mongoContainer.stop();
    }

    @BeforeEach
    void limpar() {
        banco = cliente.getDatabase("canteiro");
        banco.drop();
        aplicador = new AplicadorMongo(banco, null);
    }

    private ResultadoAplicacao aplicar(RegistroSincronizavel dto) {
        return aplicador.aplicar(Exemplos.doCanteiro(dto.excluido() ? TipoOperacao.DELETE : TipoOperacao.UPDATE,
                dto));
    }

    private Document obraNoMongo(String id) {
        return banco.getCollection("obras").find(new Document("_id", id)).first();
    }

    @Test
    @DisplayName("as oito entidades chegam ao MongoDB no formato da API; o alvará embutido na obra")
    void deveGravarTodasEntidadesQuandoEventosDoCanteiro() {
        for (RegistroSincronizavel dto : Exemplos.umDeCada()) {
            assertThat(aplicar(dto)).isEqualTo(ResultadoAplicacao.APLICADO);
        }

        ObraDTO obra = (ObraDTO) Exemplos.umDeCada().get(0);
        assertThat(banco.getCollection("etapas").countDocuments()).isEqualTo(1);
        assertThat(banco.getCollection("consumos").countDocuments()).isEqualTo(1);
        Document consumo = banco.getCollection("consumos").find().first();
        assertThat(consumo.get("quantidade")).isInstanceOf(org.bson.types.Decimal128.class);
        assertThat(banco.getCollection("obras").find().first().get("alvara", Document.class).getString("numero"))
                .isEqualTo("ALV-2026/0042");
        assertThat(obra).isNotNull();
    }

    @Test
    @DisplayName("versão mais nova substitui; mais antiga e empate (vence o escritório) são descartados")
    void deveAplicarUltimaEscritaVenceQuandoMesmoRegistro() {
        String id = Exemplos.id();
        Instant t0 = Exemplos.AGORA;
        aplicar(Exemplos.obra(id, "Original", t0));

        assertThat(aplicar(Exemplos.obra(id, "Mais nova", t0.plusSeconds(10)))).isEqualTo(ResultadoAplicacao.APLICADO);
        assertThat(aplicar(Exemplos.obra(id, "Velha", t0.plusSeconds(5)))).isEqualTo(ResultadoAplicacao.DESCARTADO_LWW);
        assertThat(aplicar(Exemplos.obra(id, "Empate", t0.plusSeconds(10))))
                .isEqualTo(ResultadoAplicacao.DESCARTADO_LWW);

        assertThat(obraNoMongo(id).getString("nome")).isEqualTo("Mais nova");
    }

    @Test
    @DisplayName("atualizar a obra preserva o alvará embutido e campos gravados pela API")
    void devePreservarAlvaraQuandoObraAtualizada() {
        ObraDTO obra = Exemplos.obra();
        aplicar(obra);
        aplicar(Exemplos.alvara(obra.id(), Exemplos.AGORA));
        banco.getCollection("obras").updateOne(new Document("_id", obra.id()),
                new Document("$set", new Document("_class", "ObraDocumento")));

        aplicar(Exemplos.obra(obra.id(), "Nome novo", Exemplos.AGORA.plusSeconds(60)));

        Document noMongo = obraNoMongo(obra.id());
        assertThat(noMongo.getString("nome")).isEqualTo("Nome novo");
        assertThat(noMongo.get("alvara")).isNotNull();
        assertThat(noMongo.getString("_class")).isEqualTo("ObraDocumento");
    }

    @Test
    @DisplayName("campo que ficou nulo no canteiro é removido do documento")
    void deveRemoverCampoQuandoFicaNulo() {
        ObraDTO obra = Exemplos.obra();
        aplicar(obra);
        ObraDTO semResponsavel = new ObraDTO(obra.id(), obra.criadoEm(), obra.atualizadoEm().plusSeconds(1), false,
                obra.nome(), obra.endereco(), obra.cidade(), obra.uf(), null, obra.dataInicio(),
                obra.dataPrevistaFim(), obra.status());

        aplicar(semResponsavel);

        assertThat(obraNoMongo(obra.id())).doesNotContainKey("responsavelTecnico");
    }

    @Test
    @DisplayName("exclusão chega como excluido = true (exclusão lógica)")
    void deveMarcarExcluidoQuandoEventoDelete() {
        ObraDTO obra = Exemplos.obra();
        aplicar(obra);
        ObraDTO excluida = new ObraDTO(obra.id(), obra.criadoEm(), obra.atualizadoEm().plusSeconds(1), true,
                obra.nome(), obra.endereco(), obra.cidade(), obra.uf(), obra.responsavelTecnico(), obra.dataInicio(),
                obra.dataPrevistaFim(), obra.status());

        assertThat(aplicar(excluida)).isEqualTo(ResultadoAplicacao.APLICADO);

        assertThat(obraNoMongo(obra.id()).getBoolean("excluido")).isTrue();
    }

    @Test
    @DisplayName("alvará cuja obra ainda não chegou é falha recuperável")
    void deveFalharRecuperavelQuandoObraDoAlvaraAusente() {
        AlvaraDTO alvara = Exemplos.alvara(Exemplos.id(), Exemplos.AGORA);

        assertThatThrownBy(() -> aplicar(alvara))
                .isInstanceOfSatisfying(FalhaAplicacaoException.class, f -> assertThat(f.isRecuperavel()).isTrue())
                .hasMessageContaining("ainda não existe");
    }

    @Test
    @DisplayName("alvará mais antigo que o embutido é descartado; mais novo substitui")
    void deveAplicarUltimaEscritaVenceQuandoAlvara() {
        ObraDTO obra = Exemplos.obra();
        aplicar(obra);
        AlvaraDTO atual = Exemplos.alvara(obra.id(), Exemplos.AGORA.plusSeconds(10));
        aplicar(atual);
        AlvaraDTO velho = new AlvaraDTO(atual.id(), atual.criadoEm(), Exemplos.AGORA, false, obra.id(), "VELHO",
                "Prefeitura", Exemplos.HOJE, Exemplos.HOJE.plusYears(1));
        AlvaraDTO excluido = new AlvaraDTO(atual.id(), atual.criadoEm(), Exemplos.AGORA.plusSeconds(20), true,
                obra.id(), atual.numero(), atual.orgaoEmissor(), atual.dataEmissao(), atual.dataValidade());

        assertThat(aplicar(velho)).isEqualTo(ResultadoAplicacao.DESCARTADO_LWW);
        assertThat(aplicar(excluido)).isEqualTo(ResultadoAplicacao.APLICADO);

        Document embutido = obraNoMongo(obra.id()).get("alvara", Document.class);
        assertThat(embutido.getString("numero")).isEqualTo(atual.numero());
        assertThat(embutido.getBoolean("excluido")).isTrue();
    }

    @Test
    @DisplayName("conflito com índice único (mesma ordem de etapa) é falha recuperável")
    void deveFalharRecuperavelQuandoIndiceUnicoConflita() {
        banco.getCollection("etapas").createIndex(Indexes.ascending("obraId", "ordem"),
                new IndexOptions().unique(true));
        String obraId = Exemplos.id();
        aplicar(Exemplos.etapa(obraId, 1));
        EtapaDTO mesmaOrdem = Exemplos.etapa(obraId, 1);

        assertThatThrownBy(() -> aplicar(mesmaOrdem))
                .isInstanceOfSatisfying(FalhaAplicacaoException.class, f -> assertThat(f.isRecuperavel()).isTrue());
    }

    @Test
    @DisplayName("documento lido do MongoDB volta ao mesmo DTO")
    void devePreservarDtoQuandoLeDoMongo() {
        for (RegistroSincronizavel dto : Exemplos.umDeCada()) {
            aplicar(dto);
        }
        ObraDTO obra = (ObraDTO) Exemplos.umDeCada().get(0);
        EtapaDTO etapa = Exemplos.etapa(obra.id(), 2);
        aplicar(etapa);

        Document lido = banco.getCollection("etapas").find(new Document("_id", etapa.id())).first();

        assertThat(ConversorDocumentos.paraDTO(lido, EtapaDTO.class)).isEqualTo(etapa);
    }
}
