package br.ufg.inf.canteiro.orm;

import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.orm.modelo.Etapa;
import br.ufg.inf.canteiro.orm.modelo.Obra;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BancoTest extends TesteComBanco {

    @Test
    @DisplayName("cria as 9 tabelas ao abrir o banco")
    void deveCriarTodasAsTabelasQuandoAbreOBanco() {
        List<String> tabelas = sqlCru("SELECT name FROM sqlite_master WHERE type = 'table' ORDER BY name").stream()
                .map(l -> l[0]).toList();

        assertThat(tabelas).contains("obra", "alvara", "etapa", "ocorrencia", "funcionario", "alocacao", "material",
                "consumo", "outbox");
    }

    @Test
    @DisplayName("liga foreign_keys, WAL e busy_timeout na conexão usada pelo ORMLite")
    void deveAplicarPragmasQuandoAbreConexao() {
        assertThat(banco.consultarPragma("foreign_keys")).isEqualTo("1");
        assertThat(banco.consultarPragma("journal_mode")).isEqualToIgnoringCase("wal");
        assertThat(banco.consultarPragma("busy_timeout")).isEqualTo("5000");
    }

    @Test
    @DisplayName("aplica os PRAGMAs também dentro de uma transação")
    void deveAplicarPragmasQuandoEmTransacao() {
        String fk = banco.emTransacao(() -> banco.consultarPragma("foreign_keys"));

        assertThat(fk).isEqualTo("1");
    }

    @Test
    @DisplayName("cria os quatro índices únicos parciais com WHERE excluido = 0")
    void deveCriarIndicesParciaisQuandoAbreOBanco() {
        String sqls = sqlCru("SELECT sql FROM sqlite_master WHERE type = 'index' AND name LIKE 'ux_%'").stream()
                .map(l -> l[0]).collect(Collectors.joining("\n"));

        assertThat(sqls).contains("ux_alvara_obra", "ux_alvara_numero", "ux_funcionario_cpf", "ux_etapa_obra_ordem");
        assertThat(sqls.split("\n")).allMatch(s -> s.endsWith("WHERE excluido = 0"));
    }

    @Test
    @DisplayName("declara as chaves estrangeiras com REFERENCES")
    void deveDeclararChavesEstrangeirasQuandoCriaTabelas() {
        String ddl = sqlCruValor("SELECT sql FROM sqlite_master WHERE name = 'consumo'");

        assertThat(ddl).contains("REFERENCES material(id)", "REFERENCES etapa(id)");
    }

    @Test
    @DisplayName("o SQLite recusa chave estrangeira para registro inexistente")
    void deveRecusarChaveEstrangeiraQuandoPaiNaoExiste() {
        Etapa etapa = new Etapa();
        etapa.setId(Exemplos.id());
        etapa.setCriadoEm(Exemplos.AGORA);
        etapa.setAtualizadoEm(Exemplos.AGORA);
        etapa.setObra(Obra.referencia(Exemplos.id()));
        etapa.setNome("Fundação");
        etapa.setOrdem(1);
        etapa.setDataInicioPrevista(LocalDate.of(2026, 2, 1));
        etapa.setDataFimPrevista(LocalDate.of(2026, 3, 1));
        etapa.setStatus(br.ufg.inf.canteiro.comum.dominio.StatusEtapa.NAO_INICIADA);

        assertThatThrownBy(() -> banco.dao(Etapa.class).create(etapa))
                .hasStackTraceContaining("FOREIGN KEY constraint failed");
    }

    @Test
    @DisplayName("grava boolean como inteiro 0/1 (o que os índices parciais comparam)")
    void deveGravarBooleanComoInteiroQuandoPersiste() {
        ObraDTO obra = novaObra();
        repos.obras().excluir(obra.id());
        novaObra();

        List<String[]> linhas = sqlCru("SELECT typeof(excluido), excluido FROM obra ORDER BY excluido");

        assertThat(linhas).extracting(l -> l[0]).containsOnly("integer");
        assertThat(linhas).extracting(l -> l[1]).containsExactly("0", "1");
    }

    @Test
    @DisplayName("grava Instant e LocalDate como texto ISO-8601")
    void deveGravarDatasComoTextoIsoQuandoPersiste() {
        ObraDTO obra = novaObra();

        String[] linha = sqlCru("SELECT typeof(criado_em), criado_em, typeof(data_inicio), data_inicio FROM obra"
                + " WHERE id = '" + obra.id() + "'").get(0);

        assertThat(linha).containsExactly("text", "2026-12-02T13:48:00.000000000Z", "text", "2026-01-10");
    }

    @Test
    @DisplayName("BigDecimal é gravado como texto e preserva a escala")
    void devePreservarEscalaDoBigDecimalQuandoLeDeVolta() {
        MaterialDTO material = repos.materiais().inserir(Exemplos.material("Areia média",
                br.ufg.inf.canteiro.comum.dominio.Unidade.M3, "120.50"));
        ObraDTO obra = novaObra();
        EtapaDTO etapa = novaEtapa(obra.id(), 1);
        ConsumoDTO consumo = repos.consumos().inserir(Exemplos.consumo(material.id(), etapa.id(), "2.500"));

        ConsumoDTO lido = repos.consumos().buscarPorId(consumo.id()).orElseThrow();

        assertThat(lido.quantidade()).isEqualTo(new BigDecimal("2.500")).hasScaleOf(3);
        assertThat(lido.custoUnitarioNaData()).isEqualTo(new BigDecimal("120.50")).hasScaleOf(2);
        assertThat(sqlCruValor("SELECT typeof(quantidade) FROM consumo")).isEqualTo("text");
    }

    @Test
    @DisplayName("reabrir o mesmo arquivo mantém os dados e não recria o esquema")
    void deveManterDadosQuandoReabreOMesmoArquivo() {
        ObraDTO obra = novaObra();
        banco.close();

        banco = new Banco("jdbc:sqlite:" + pasta.resolve("canteiro-teste.sqlite"), relogio);

        assertThat(new br.ufg.inf.canteiro.orm.repositorio.Repositorios(banco).obras().buscarPorId(obra.id()))
                .isPresent();
    }

    @Test
    @DisplayName("cria a pasta do arquivo quando ela não existe")
    void deveCriarPastaQuandoNaoExiste() {
        Path arquivo = pasta.resolve("sub/pasta/outro.sqlite");

        try (Banco outro = new Banco("jdbc:sqlite:" + arquivo)) {
            assertThat(outro.getUrl()).endsWith("outro.sqlite");
        }

        assertThat(Files.exists(arquivo)).isTrue();
    }

    @Test
    @DisplayName("usa a propriedade canteiro.db.url quando definida e ~/.canteiro quando não")
    void deveUsarPropriedadeDeSistemaQuandoDefinida() {
        String anterior = System.getProperty(Banco.PROPRIEDADE_URL);
        try {
            System.setProperty(Banco.PROPRIEDADE_URL, "jdbc:sqlite:/tmp/x.sqlite");
            assertThat(Banco.urlConfigurada()).isEqualTo("jdbc:sqlite:/tmp/x.sqlite");
            System.clearProperty(Banco.PROPRIEDADE_URL);
            assertThat(Banco.urlConfigurada())
                    .isEqualTo("jdbc:sqlite:" + Path.of(System.getProperty("user.home"), ".canteiro", "canteiro.sqlite"));
        } finally {
            if (anterior != null) {
                System.setProperty(Banco.PROPRIEDADE_URL, anterior);
            }
        }
    }

    @Test
    @DisplayName("transação desfaz tudo e relança a exceção original")
    void deveDesfazerERelancarQuandoOperacaoFalha() {
        assertThatThrownBy(() -> banco.emTransacao(() -> {
            novaObra();
            throw new ValidacaoException("campo", "inválido");
        })).isInstanceOf(ValidacaoException.class);

        assertThat(repos.obras().listar()).isEmpty();
    }

    @Test
    @DisplayName("SQL inválido vira PersistenciaException")
    void deveLancarPersistenciaExceptionQuandoSqlFalha() {
        assertThatThrownBy(() -> banco.emTransacao(() -> executarCru("INSERT INTO tabela_inexistente VALUES (1)")))
                .isInstanceOf(PersistenciaException.class);
    }

    @Test
    @DisplayName("várias threads gravando ao mesmo tempo não perdem escritas nem eventos")
    void deveSerializarEscritasQuandoThreadsConcorrentes() throws Exception {
        int porThread = 15;
        java.util.concurrent.ExecutorService executor = java.util.concurrent.Executors.newFixedThreadPool(3);
        try {
            List<java.util.concurrent.Future<?>> tarefas = new java.util.ArrayList<>();
            for (int t = 0; t < 3; t++) {
                int thread = t;
                tarefas.add(executor.submit(() -> {
                    for (int i = 0; i < porThread; i++) {
                        repos.obras().inserir(Exemplos.obra("Obra " + thread + "-" + i));
                        repos.outbox().contarPendentes();
                    }
                }));
            }
            for (java.util.concurrent.Future<?> tarefa : tarefas) {
                tarefa.get();
            }
        } finally {
            executor.shutdown();
        }

        assertThat(repos.obras().contar()).isEqualTo(3L * porThread);
        assertThat(repos.outbox().contar()).isEqualTo(3L * porThread);
    }

    @Test
    @DisplayName("rejeita nome de PRAGMA com caracteres inválidos")
    void deveRejeitarPragmaQuandoNomeInvalido() {
        assertThatThrownBy(() -> banco.consultarPragma("foreign_keys; DROP TABLE obra"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
