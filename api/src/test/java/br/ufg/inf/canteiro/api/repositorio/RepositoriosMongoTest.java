package br.ufg.inf.canteiro.api.repositorio;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.config.IndicesMongo;
import br.ufg.inf.canteiro.api.config.MongoConfig;
import br.ufg.inf.canteiro.api.documento.ConsumoDocumento;
import br.ufg.inf.canteiro.api.documento.EtapaDocumento;
import br.ufg.inf.canteiro.api.documento.FuncionarioDocumento;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Repositórios contra um MongoDB real (Testcontainers). Só roda com {@code mvn -Pintegracao verify} (precisa de
 * Docker).
 */
@Tag("integracao")
@DataMongoTest
@Testcontainers
@Import({MongoConfig.class, IndicesMongo.class})
class RepositoriosMongoTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Autowired
    private ObraRepositorio obras;
    @Autowired
    private EtapaRepositorio etapas;
    @Autowired
    private FuncionarioRepositorio funcionarios;
    @Autowired
    private ConsumoRepositorio consumos;
    @Autowired
    private MongoTemplate template;
    @Autowired
    private IndicesMongo indices;

    @BeforeEach
    void limpar() {
        // apaga só os documentos: os índices (criados uma vez por IndicesMongo) precisam continuar existindo
        assertThat(indices.garantirIndices()).isTrue();
        for (String colecao : template.getCollectionNames()) {
            template.getCollection(colecao).deleteMany(new Document());
        }
    }

    @Test
    @DisplayName("obras: consultas derivadas ignoram excluídas e filtram por status e nome")
    void deveFiltrarExcluidasQuandoListaObras() {
        ObraDocumento ativa = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
        ObraDocumento excluida = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
        excluida.setExcluido(true);
        obras.saveAll(List.of(ativa, excluida));

        assertThat(obras.findByExcluidoFalseOrderByNomeAsc()).extracting(ObraDocumento::getId)
                .containsExactly(ativa.getId());
        assertThat(obras.findByExcluidoFalseAndStatusAndNomeContainingIgnoreCaseOrderByNomeAsc(
                StatusObra.EM_ANDAMENTO, "ipê amarelo")).hasSize(1);
        assertThat(obras.findByIdAndExcluidoFalse(excluida.getId())).isEmpty();
    }

    @Test
    @DisplayName("alvará: fica embutido em obras.alvara com o campo 'id' e número único entre os ativos")
    void deveEmbutirAlvaraEGarantirNumeroUnicoEntreAtivos() {
        ObraDocumento a = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
        a.setAlvara(Exemplos.alvaraEmbutido(false));
        obras.save(a);
        ObraDocumento b = Exemplos.obraDoc(StatusObra.PLANEJADA);
        b.setAlvara(Exemplos.alvaraEmbutido(false));

        Document bruto = template.getCollection("obras").find(new Document("_id", a.getId())).first();
        assertThat(bruto.get("alvara", Document.class)).containsKey("id").doesNotContainKey("_id");
        assertThat(obras.existsByAlvaraNumeroAndAlvaraExcluidoFalseAndIdNot("ALV-2026/0042", b.getId())).isTrue();
        assertThatThrownBy(() -> obras.save(b)).isInstanceOf(DuplicateKeyException.class);

        a.getAlvara().setExcluido(true);
        obras.save(a);
        assertThatCode(() -> obras.save(b)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("funcionário: CPF único só entre os não excluídos (índice parcial)")
    void devePermitirRecadastroDeCpfQuandoAnteriorExcluido() {
        FuncionarioDocumento primeiro = Exemplos.funcionarioDoc(true);
        funcionarios.insert(primeiro);

        assertThatThrownBy(() -> funcionarios.insert(Exemplos.funcionarioDoc(true)))
                .isInstanceOf(DuplicateKeyException.class);

        primeiro.setExcluido(true);
        funcionarios.save(primeiro);
        assertThatCode(() -> funcionarios.insert(Exemplos.funcionarioDoc(true))).doesNotThrowAnyException();
        assertThat(funcionarios.existsByCpfAndExcluidoFalseAndIdNot("52998224725", primeiro.getId())).isTrue();
    }

    @Test
    @DisplayName("etapa: ordem única por obra entre as não excluídas")
    void deveRejeitarOrdemDuplicadaQuandoEtapasAtivas() {
        String obraId = Exemplos.id();
        etapas.insert(Exemplos.etapaDoc(obraId, 1, 0));

        assertThatThrownBy(() -> etapas.insert(Exemplos.etapaDoc(obraId, 1, 0)))
                .isInstanceOf(DuplicateKeyException.class);
        assertThatCode(() -> etapas.insert(Exemplos.etapaDoc(Exemplos.id(), 1, 0))).doesNotThrowAnyException();
        assertThat(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(obraId)).extracting(EtapaDocumento::getOrdem)
                .containsExactly(1);
    }

    @Test
    @DisplayName("consumo: decimais gravados como Decimal128 e datas preservadas")
    void deveGravarDecimal128QuandoSalvaConsumo() {
        ConsumoDocumento consumo = Exemplos.consumoDoc(Exemplos.id(), Exemplos.id(), "12.500", "35.90");
        consumos.insert(consumo);

        Document bruto = template.getCollection("consumos").find(new Document("_id", consumo.getId())).first();
        assertThat(bruto.get("quantidade")).isInstanceOf(Decimal128.class);
        ConsumoDocumento lido = consumos.findByIdAndExcluidoFalse(consumo.getId()).orElseThrow();
        assertThat(lido.getQuantidade()).isEqualTo(new BigDecimal("12.500"));
        assertThat(lido.getData()).isEqualTo(LocalDate.of(2026, 11, 30));
        assertThat(consumos.existsByMaterialIdAndExcluidoFalse(consumo.getMaterialId())).isTrue();
    }
}
