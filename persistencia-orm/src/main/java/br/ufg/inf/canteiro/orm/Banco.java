package br.ufg.inf.canteiro.orm;

import br.ufg.inf.canteiro.orm.modelo.Alocacao;
import br.ufg.inf.canteiro.orm.modelo.Alvara;
import br.ufg.inf.canteiro.orm.modelo.Consumo;
import br.ufg.inf.canteiro.orm.modelo.Etapa;
import br.ufg.inf.canteiro.orm.modelo.Funcionario;
import br.ufg.inf.canteiro.orm.modelo.Material;
import br.ufg.inf.canteiro.orm.modelo.Obra;
import br.ufg.inf.canteiro.orm.modelo.Ocorrencia;
import br.ufg.inf.canteiro.orm.modelo.RecebimentoRemoto;
import br.ufg.inf.canteiro.orm.modelo.RegistroOutbox;
import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.dao.GenericRawResults;
import com.j256.ormlite.jdbc.JdbcDatabaseConnection;
import com.j256.ormlite.jdbc.JdbcPooledConnectionSource;
import com.j256.ormlite.jdbc.db.SqliteDatabaseType;
import com.j256.ormlite.logger.Logger;
import com.j256.ormlite.misc.TransactionManager;
import com.j256.ormlite.support.ConnectionSource;
import com.j256.ormlite.support.DatabaseConnection;
import com.j256.ormlite.table.TableUtils;
import org.slf4j.LoggerFactory;
import org.sqlite.SQLiteConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;

/**
 * Abre o banco SQLite local, cria o esquema e oferece DAOs e transações.
 *
 * <p>Ao abrir: aplica {@code PRAGMA foreign_keys = ON}, {@code journal_mode = WAL} e {@code busy_timeout = 5000} em
 * <b>toda</b> conexão (o desktop e o integrador abrem o mesmo arquivo), cria as tabelas que faltarem
 * ({@code TableUtils.createTableIfNotExists}) e os índices únicos parciais ({@code ... WHERE excluido = 0}).</p>
 *
 * <p>Conexões: usa um {@link JdbcPooledConnectionSource} (seguro para várias threads, ex.: interface JavaFX +
 * {@code PublicadorOutbox}). Os PRAGMAs são passados como propriedades do driver {@code sqlite-jdbc}
 * ({@link SQLiteConfig}) na criação de cada conexão do pool, e as transações começam com {@code BEGIN IMMEDIATE},
 * que reserva a escrita no início e respeita o {@code busy_timeout} quando outro processo está gravando.
 * Não use {@code jdbc:sqlite::memory:}: cada conexão do pool veria um banco diferente.</p>
 *
 * <p>Uso típico: {@code try (Banco banco = new Banco()) { Repositorios repos = new Repositorios(banco); ... }}.</p>
 */
public class Banco implements AutoCloseable {

    /** Propriedade de sistema que sobrescreve a URL JDBC do banco. */
    public static final String PROPRIEDADE_URL = "canteiro.db.url";

    /** Tempo máximo, em milissegundos, que uma conexão espera por outra que está gravando. */
    public static final int BUSY_TIMEOUT_MS = 5000;

    /** Índices únicos parciais: unicidade só entre registros não excluídos (decisão D9). */
    static final List<String> INDICES_UNICOS_PARCIAIS = List.of(
            "CREATE UNIQUE INDEX IF NOT EXISTS ux_alvara_obra ON alvara(obra_id) WHERE excluido = 0",
            "CREATE UNIQUE INDEX IF NOT EXISTS ux_alvara_numero ON alvara(numero) WHERE excluido = 0",
            "CREATE UNIQUE INDEX IF NOT EXISTS ux_funcionario_cpf ON funcionario(cpf) WHERE excluido = 0",
            "CREATE UNIQUE INDEX IF NOT EXISTS ux_etapa_obra_ordem ON etapa(obra_id, ordem) WHERE excluido = 0");

    /** Classes mapeadas, na ordem de criação (pais antes dos filhos). */
    static final List<Class<?>> CLASSES = List.of(Obra.class, Alvara.class, Etapa.class, Ocorrencia.class,
            Funcionario.class, Alocacao.class, Material.class, Consumo.class, RegistroOutbox.class,
            RecebimentoRemoto.class);

    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger(Banco.class);

    private final String url;
    private final Clock relogio;
    private final ConnectionSource fonte;

    /**
     * Abre o banco na URL configurada ({@link #urlConfigurada()}) com o relógio do sistema.
     *
     * @throws PersistenciaException se o banco não puder ser aberto ou o esquema não puder ser criado
     */
    public Banco() {
        this(urlConfigurada(), Clock.systemDefaultZone());
    }

    /**
     * Abre o banco na URL informada com o relógio do sistema.
     *
     * @param url URL JDBC (ex.: {@code jdbc:sqlite:/tmp/teste.sqlite})
     * @throws PersistenciaException se o banco não puder ser aberto ou o esquema não puder ser criado
     */
    public Banco(String url) {
        this(url, Clock.systemDefaultZone());
    }

    /**
     * Abre o banco na URL informada usando o relógio dado para carimbos de tempo e "hoje" (útil em testes).
     *
     * @param url     URL JDBC do SQLite
     * @param relogio relógio usado pelos repositórios e pelo outbox
     * @throws PersistenciaException se o banco não puder ser aberto ou o esquema não puder ser criado
     */
    public Banco(String url, Clock relogio) {
        this.url = Objects.requireNonNull(url, "url");
        this.relogio = Objects.requireNonNull(relogio, "relogio");
        criarPastaDoArquivo(url);
        try {
            this.fonte = new FonteConexoesSqlite(url);
        } catch (SQLException e) {
            throw new PersistenciaException("Não foi possível abrir o banco " + url, e);
        }
        try {
            criarEsquema();
        } catch (SQLException | RuntimeException e) {
            fecharSilenciosamente();
            throw e instanceof PersistenciaException pe ? pe
                    : new PersistenciaException("Não foi possível criar o esquema do banco " + url, e);
        }
        LOG.info("Banco SQLite aberto em {}", url);
    }

    /**
     * Devolve a URL JDBC a usar: a propriedade de sistema {@value #PROPRIEDADE_URL}, se definida, ou
     * {@code jdbc:sqlite:${user.home}/.canteiro/canteiro.sqlite}.
     *
     * @return URL JDBC do SQLite
     */
    public static String urlConfigurada() {
        String propriedade = System.getProperty(PROPRIEDADE_URL);
        if (propriedade != null && !propriedade.isBlank()) {
            return propriedade.strip();
        }
        Path arquivo = Path.of(System.getProperty("user.home"), ".canteiro", "canteiro.sqlite");
        return "jdbc:sqlite:" + arquivo;
    }

    /**
     * Devolve a URL JDBC deste banco.
     *
     * @return URL JDBC
     */
    public String getUrl() {
        return url;
    }

    /**
     * Devolve o relógio usado para carimbos de tempo e para a data de "hoje".
     *
     * @return relógio
     */
    public Clock getRelogio() {
        return relogio;
    }

    /**
     * Devolve a fonte de conexões do ORMLite.
     *
     * @return fonte de conexões
     */
    public ConnectionSource getFonteConexoes() {
        return fonte;
    }

    /**
     * Devolve o DAO do ORMLite para uma classe mapeada (com cache por fonte de conexões).
     *
     * @param classe classe anotada com {@code @DatabaseTable}
     * @param <T>    tipo da entidade
     * @return DAO com chave {@link String}
     * @throws PersistenciaException se o DAO não puder ser criado
     */
    public <T> Dao<T, String> dao(Class<T> classe) {
        try {
            return DaoManager.createDao(fonte, classe);
        } catch (SQLException e) {
            throw new PersistenciaException("Não foi possível criar o DAO de " + classe.getSimpleName(), e);
        }
    }

    /**
     * Executa a operação numa transação ({@code TransactionManager.callInTransaction}): confirma se ela terminar
     * normalmente e desfaz tudo se lançar exceção. Se já houver uma transação aberta nesta thread, a operação
     * participa dela (sem transação aninhada).
     *
     * <p>Exceções não verificadas lançadas pela operação (ex.: {@code ValidacaoException}) são relançadas como
     * estão; {@link SQLException} vira {@link PersistenciaException}.</p>
     *
     * @param operacao código a executar
     * @param <T>      tipo do resultado
     * @return resultado da operação
     * @throws PersistenciaException se o banco falhar
     */
    public <T> T emTransacao(Callable<T> operacao) {
        Objects.requireNonNull(operacao, "operacao");
        try {
            if (fonte.getSpecialConnection(null) != null) {
                return operacao.call();
            }
            return TransactionManager.callInTransaction(fonte, operacao);
        } catch (SQLException e) {
            throw traduzir(e);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new PersistenciaException("Falha na operação transacional", e);
        }
    }

    /**
     * Executa a operação numa transação, sem resultado. Mesmas regras de {@link #emTransacao(Callable)}.
     *
     * @param operacao código a executar
     * @throws PersistenciaException se o banco falhar
     */
    public void executarEmTransacao(Runnable operacao) {
        Objects.requireNonNull(operacao, "operacao");
        emTransacao(() -> {
            operacao.run();
            return null;
        });
    }

    /**
     * Consulta o valor de um PRAGMA na conexão usada pelo ORMLite (diagnóstico e testes).
     *
     * @param nome nome do PRAGMA (só letras e sublinhado, ex.: {@code foreign_keys})
     * @return valor devolvido pelo SQLite, como texto
     * @throws IllegalArgumentException se o nome tiver outros caracteres
     * @throws PersistenciaException    se a consulta falhar
     */
    public String consultarPragma(String nome) {
        if (nome == null || !nome.matches("[a-z_]+")) {
            throw new IllegalArgumentException("Nome de PRAGMA inválido: " + nome);
        }
        try (GenericRawResults<String[]> resultado = dao(RegistroOutbox.class).queryRaw("PRAGMA " + nome)) {
            String[] linha = resultado.getFirstResult();
            return linha == null ? null : linha[0];
        } catch (Exception e) {
            throw new PersistenciaException("Não foi possível consultar PRAGMA " + nome, e);
        }
    }

    /**
     * Fecha todas as conexões do pool.
     */
    @Override
    public void close() {
        fecharSilenciosamente();
        LOG.info("Banco SQLite fechado: {}", url);
    }

    private void criarEsquema() throws SQLException {
        for (Class<?> classe : CLASSES) {
            TableUtils.createTableIfNotExists(fonte, classe);
        }
        Dao<RegistroOutbox, String> dao = dao(RegistroOutbox.class);
        for (String ddl : INDICES_UNICOS_PARCIAIS) {
            dao.executeRaw(ddl);
        }
    }

    private void fecharSilenciosamente() {
        try {
            fonte.close();
        } catch (Exception e) {
            LOG.warn("Falha ao fechar o banco {}", url, e);
        }
    }

    private static PersistenciaException traduzir(SQLException e) {
        // o ORMLite embrulha numa SQLException qualquer exceção não-SQL lançada dentro da transação
        if (e.getClass() == SQLException.class && e.getCause() instanceof RuntimeException causa) {
            throw causa;
        }
        return new PersistenciaException("Falha no banco: " + e.getMessage(), e);
    }

    private static void criarPastaDoArquivo(String url) {
        String prefixo = "jdbc:sqlite:";
        if (!url.startsWith(prefixo)) {
            return;
        }
        String caminho = url.substring(prefixo.length());
        int consulta = caminho.indexOf('?');
        if (consulta >= 0) {
            caminho = caminho.substring(0, consulta);
        }
        if (caminho.isBlank() || caminho.startsWith(":memory:") || caminho.startsWith("file:")) {
            return;
        }
        Path pasta = Path.of(caminho).toAbsolutePath().getParent();
        if (pasta != null && !Files.isDirectory(pasta)) {
            try {
                Files.createDirectories(pasta);
            } catch (IOException e) {
                throw new PersistenciaException("Não foi possível criar a pasta do banco: " + pasta, e);
            }
        }
    }

    /**
     * Pool de conexões que cria cada conexão com os PRAGMAs do projeto.
     */
    private static final class FonteConexoesSqlite extends JdbcPooledConnectionSource {

        FonteConexoesSqlite(String url) throws SQLException {
            super(url, new SqliteDatabaseType());
        }

        @Override
        protected DatabaseConnection makeConnection(Logger logger) throws SQLException {
            SQLiteConfig config = new SQLiteConfig();
            config.enforceForeignKeys(true);
            config.setJournalMode(SQLiteConfig.JournalMode.WAL);
            config.setBusyTimeout(BUSY_TIMEOUT_MS);
            config.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
            DatabaseConnection conexao = new JdbcDatabaseConnection(config.createConnection(url));
            conexao.setAutoCommit(true);
            return conexao;
        }
    }
}
