package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import br.ufg.inf.canteiro.orm.Banco;
import br.ufg.inf.canteiro.orm.PersistenciaException;
import br.ufg.inf.canteiro.orm.modelo.EntidadeBase;
import br.ufg.inf.canteiro.orm.outbox.GravadorOutbox;
import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.stmt.SelectArg;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * Base dos repositórios das 8 entidades sincronizáveis: encapsula um {@link Dao} do ORMLite e implementa o ciclo
 * de vida comum a todas elas.
 *
 * <p><b>API:</b> leituras devolvem DTOs de {@code comum} (o que o desktop e as regras de domínio usam);
 * {@link #buscarEntidadePorId(String)} devolve a entidade ORMLite, para navegar pelas {@code ForeignCollection}.
 * Escritas aceitam o DTO ou a entidade.</p>
 *
 * <ul>
 *   <li>{@code inserir}: gera o {@code id} (UUID) se vier nulo, define {@code criadoEm = atualizadoEm = agora},
 *       valida com as regras de {@code comum} e grava a entidade + um evento {@code CREATE} no outbox, na mesma
 *       transação.</li>
 *   <li>{@code atualizar}: mantém {@code criadoEm}, avança {@code atualizadoEm}, valida e grava + {@code UPDATE}.</li>
 *   <li>{@code excluir}: exclusão lógica ({@code excluido = true}, avança {@code atualizadoEm}) com cascata lógica
 *       (modelo de domínio §4); cada registro excluído gera o seu evento {@code DELETE}.</li>
 *   <li>{@code aplicarRemoto}: usado só pelo integrador; grava sem validar e sem outbox, aplicando "última escrita
 *       vence".</li>
 * </ul>
 *
 * <p>Carimbos de tempo vêm do relógio do {@link Banco}, truncados em milissegundos (a precisão do MongoDB), e
 * {@code atualizadoEm} sempre cresce a cada escrita do mesmo registro. Consultas padrão ignoram registros
 * excluídos. Todas as operações de escrita participam de uma transação já aberta na thread
 * ({@link Banco#emTransacao}), se houver.</p>
 *
 * @param <E> entidade ORMLite
 * @param <D> DTO correspondente em {@code comum}
 */
public abstract class RepositorioBase<E extends EntidadeBase, D extends RegistroSincronizavel> {

    private static final Logger LOG = LoggerFactory.getLogger(RepositorioBase.class);

    /** Fachada com os demais repositórios (consultas a entidades relacionadas e cascata). */
    protected final Repositorios repositorios;
    /** Banco em uso. */
    protected final Banco banco;
    /** DAO do ORMLite da entidade. */
    protected final Dao<E, String> dao;

    private final GravadorOutbox gravadorOutbox;
    private final Class<D> classeDTO;
    private final String nomeEntidade;
    private final Function<E, D> paraDTO;
    private final Function<D, E> paraEntidade;

    RepositorioBase(Repositorios repositorios, Class<E> classeEntidade, Class<D> classeDTO, String nomeEntidade,
                    Function<E, D> paraDTO, Function<D, E> paraEntidade) {
        this.repositorios = repositorios;
        this.banco = repositorios.banco();
        this.gravadorOutbox = repositorios.gravadorOutbox();
        this.dao = banco.dao(classeEntidade);
        this.classeDTO = classeDTO;
        this.nomeEntidade = nomeEntidade;
        this.paraDTO = paraDTO;
        this.paraEntidade = paraEntidade;
    }

    /**
     * Devolve o nome da entidade no contrato de eventos (ex.: {@code Obra}).
     *
     * @return nome da entidade
     */
    public String getNomeEntidade() {
        return nomeEntidade;
    }

    // ------------------------------------------------------------------ leitura

    /**
     * Busca um registro não excluído pelo id.
     *
     * @param id id do registro (pode ser nulo)
     * @return o DTO, ou vazio se não existir ou estiver excluído
     * @throws PersistenciaException se a consulta falhar
     */
    public Optional<D> buscarPorId(String id) {
        return buscarEntidadePorId(id).map(paraDTO);
    }

    /**
     * Busca a entidade ORMLite não excluída pelo id. Útil para navegar pelas {@code ForeignCollection}
     * (ex.: {@code obra.getEtapas()}), que só funcionam em entidades lidas por um DAO.
     *
     * @param id id do registro (pode ser nulo)
     * @return a entidade, ou vazio se não existir ou estiver excluída
     * @throws PersistenciaException se a consulta falhar
     */
    public Optional<E> buscarEntidadePorId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(sql(() -> dao.queryForId(id))).filter(e -> !e.isExcluido());
    }

    /**
     * Lista os registros não excluídos, na ordenação padrão da entidade.
     *
     * @return DTOs não excluídos
     * @throws PersistenciaException se a consulta falhar
     */
    public List<D> listar() {
        return consultar(qb -> {
            qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false);
            ordenar(qb);
        });
    }

    /**
     * Conta os registros não excluídos.
     *
     * @return quantidade de registros ativos
     * @throws PersistenciaException se a consulta falhar
     */
    public long contar() {
        return sql(() -> {
            QueryBuilder<E, String> qb = dao.queryBuilder();
            qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false);
            return qb.countOf();
        });
    }

    // ------------------------------------------------------------------ escrita

    /**
     * Insere um registro: gera o id se vier nulo, preenche os carimbos de tempo, valida com as regras de
     * {@code comum} e grava a entidade e o evento {@code CREATE} no outbox na mesma transação.
     *
     * @param dto dados do registro; {@code id}, {@code criadoEm}, {@code atualizadoEm} e {@code excluido} são
     *            preenchidos pelo repositório (um {@code id} informado é mantido)
     * @return o registro como foi gravado (com id, carimbos e campos derivados)
     * @throws ValidacaoException             se algum campo for inválido
     * @throws RegraDeNegocioException        se uma regra for violada (unicidade, vínculo, id já usado...)
     * @throws EntidadeNaoEncontradaException se um registro referenciado não existir ou estiver excluído
     * @throws PersistenciaException          se o banco falhar
     */
    public D inserir(D dto) {
        Objects.requireNonNull(dto, "dto");
        return banco.emTransacao(() -> {
            Instant agora = agora();
            E entidade = paraEntidade.apply(dto);
            if (entidade.getId() == null) {
                entidade.setId(UUID.randomUUID().toString());
            }
            entidade.setCriadoEm(agora);
            entidade.setAtualizadoEm(agora);
            entidade.setExcluido(false);
            D preparado = prepararInsercao(paraDTO.apply(entidade));
            if (sql(() -> dao.idExists(preparado.id()))) {
                throw new RegraDeNegocioException("Já existe um registro de " + nomeEntidade + " com o id "
                        + preparado.id() + ".");
            }
            sql(() -> dao.create(paraEntidade.apply(preparado)));
            gravadorOutbox.registrar(TipoOperacao.CREATE, preparado);
            LOG.info("{} inserido(a): {}", nomeEntidade, preparado.id());
            return preparado;
        });
    }

    /**
     * Insere a partir da entidade ORMLite. Mesmas regras de {@link #inserir(RegistroSincronizavel)}.
     *
     * @param entidade entidade a inserir
     * @return a entidade como foi gravada, relida do banco (com {@code ForeignCollection} ativas)
     * @throws ValidacaoException             se algum campo for inválido
     * @throws RegraDeNegocioException        se uma regra for violada
     * @throws EntidadeNaoEncontradaException se um registro referenciado não existir ou estiver excluído
     * @throws PersistenciaException          se o banco falhar
     */
    public E inserir(E entidade) {
        Objects.requireNonNull(entidade, "entidade");
        return reler(inserir(paraDTO.apply(entidade)));
    }

    /**
     * Atualiza um registro não excluído: mantém {@code criadoEm}, avança {@code atualizadoEm}, valida e grava
     * a entidade e o evento {@code UPDATE} no outbox na mesma transação.
     *
     * @param dto novos dados; {@code id} obrigatório. {@code criadoEm}, {@code atualizadoEm} e {@code excluido}
     *            informados são ignorados
     * @return o registro como foi gravado
     * @throws ValidacaoException             se algum campo for inválido ou o id faltar
     * @throws RegraDeNegocioException        se uma regra for violada
     * @throws EntidadeNaoEncontradaException se o registro (ou um referenciado) não existir ou estiver excluído
     * @throws PersistenciaException          se o banco falhar
     */
    public D atualizar(D dto) {
        Objects.requireNonNull(dto, "dto");
        if (dto.id() == null) {
            throw new ValidacaoException("id", "é obrigatório para atualizar");
        }
        return banco.emTransacao(() -> {
            D atual = exigir(buscarPorId(dto.id()), nomeEntidade, dto.id());
            E entidade = paraEntidade.apply(dto);
            entidade.setCriadoEm(atual.criadoEm());
            entidade.setAtualizadoEm(proximoInstante(atual.atualizadoEm()));
            entidade.setExcluido(false);
            D preparado = prepararAtualizacao(paraDTO.apply(entidade), atual);
            sql(() -> dao.update(paraEntidade.apply(preparado)));
            gravadorOutbox.registrar(TipoOperacao.UPDATE, preparado);
            LOG.info("{} atualizado(a): {}", nomeEntidade, preparado.id());
            return preparado;
        });
    }

    /**
     * Atualiza a partir da entidade ORMLite. Mesmas regras de {@link #atualizar(RegistroSincronizavel)}.
     *
     * @param entidade entidade com os novos dados
     * @return a entidade como foi gravada, relida do banco
     * @throws ValidacaoException             se algum campo for inválido
     * @throws RegraDeNegocioException        se uma regra for violada
     * @throws EntidadeNaoEncontradaException se o registro (ou um referenciado) não existir ou estiver excluído
     * @throws PersistenciaException          se o banco falhar
     */
    public E atualizar(E entidade) {
        Objects.requireNonNull(entidade, "entidade");
        return reler(atualizar(paraDTO.apply(entidade)));
    }

    /**
     * Exclui logicamente o registro e, em cascata, seus dependentes (modelo de domínio §4). Cada registro
     * excluído gera seu próprio evento {@code DELETE}; tudo numa única transação.
     *
     * @param id id do registro
     * @throws EntidadeNaoEncontradaException se o registro não existir ou já estiver excluído
     * @throws RegraDeNegocioException        se a exclusão for proibida (ex.: funcionário com alocações)
     * @throws PersistenciaException          se o banco falhar
     */
    public void excluir(String id) {
        banco.emTransacao(() -> {
            excluirInterno(exigir(buscarPorId(id), nomeEntidade, id));
            return null;
        });
    }

    /**
     * Aplica um registro vindo do outro banco (BD2), <b>usado só pelo integrador</b>: grava (insere ou substitui)
     * sem validar regras de domínio e <b>sem</b> gerar outbox (evita eco), respeitando "última escrita vence":
     * aplica se o registro não existir localmente ou se o {@code atualizadoEm} remoto for maior ou igual ao local
     * (empate favorece o escritório, decisão D7). Caso contrário descarta e registra no log. Cada registro aplicado
     * é anotado na tabela {@code recebimento_remoto}, na mesma transação, para o desktop avisar o usuário.
     *
     * <p>Exclusões remotas chegam como DTO com {@code excluido = true} e são aplicadas como qualquer outro
     * registro, sem cascata (cada dependente tem o seu próprio evento). Uma chave estrangeira para um pai ainda
     * inexistente faz o banco recusar a gravação ({@link PersistenciaException}), e o integrador reprocessa depois.</p>
     *
     * @param dto estado remoto completo do registro ({@code id} e {@code atualizadoEm} obrigatórios)
     * @return {@code true} se aplicado; {@code false} se descartado pelo LWW
     * @throws PersistenciaException se o banco recusar a gravação (FK ausente, índice único parcial)
     */
    public boolean aplicarRemoto(D dto) {
        Objects.requireNonNull(dto, "dto");
        Objects.requireNonNull(dto.id(), "id");
        Objects.requireNonNull(dto.atualizadoEm(), "atualizadoEm");
        return banco.emTransacao(() -> {
            E local = sql(() -> dao.queryForId(dto.id()));
            if (local != null && dto.atualizadoEm().isBefore(local.getAtualizadoEm())) {
                LOG.info("LWW: {} {} remoto descartado (remoto {} é anterior ao local {})", nomeEntidade, dto.id(),
                        dto.atualizadoEm(), local.getAtualizadoEm());
                return false;
            }
            sql(() -> dao.createOrUpdate(paraEntidade.apply(dto)));
            repositorios.recebimentos().registrar(nomeEntidade, dto.id(), dto.excluido(), agora());
            LOG.info("{} {} aplicado(a) a partir do remoto ({})", nomeEntidade, dto.id(),
                    local == null ? "novo" : "substituído");
            return true;
        });
    }

    /**
     * Aplica uma entidade vinda do outro banco. Mesmas regras de {@link #aplicarRemoto(RegistroSincronizavel)}.
     *
     * @param entidade estado remoto completo do registro
     * @return {@code true} se aplicado; {@code false} se descartado pelo LWW
     * @throws PersistenciaException se o banco recusar a gravação
     */
    public boolean aplicarRemoto(E entidade) {
        Objects.requireNonNull(entidade, "entidade");
        return aplicarRemoto(paraDTO.apply(entidade));
    }

    // ------------------------------------------------------------------ pontos de extensão

    /**
     * Define a ordenação padrão de {@link #listar()}.
     *
     * @param qb consulta a ordenar
     * @throws SQLException se a coluna não existir
     */
    protected abstract void ordenar(QueryBuilder<E, String> qb) throws SQLException;

    /**
     * Valida e completa um registro novo (id e carimbos já preenchidos). Executa dentro da transação.
     *
     * @param novo registro a inserir
     * @return o registro a gravar (pode ter campos derivados preenchidos)
     */
    protected D prepararInsercao(D novo) {
        return novo;
    }

    /**
     * Valida e completa uma atualização (carimbos já ajustados). Executa dentro da transação.
     *
     * @param novo  registro com os novos dados
     * @param atual registro como está gravado
     * @return o registro a gravar
     */
    protected D prepararAtualizacao(D novo, D atual) {
        return novo;
    }

    /**
     * Verifica se o registro pode ser excluído; lança {@link RegraDeNegocioException} se não puder.
     *
     * @param atual registro a excluir
     */
    protected void verificarExclusao(D atual) {
        // por padrão, qualquer registro pode ser excluído
    }

    /**
     * Exclui logicamente os dependentes do registro (cascata), antes do próprio registro.
     *
     * @param atual registro sendo excluído
     */
    protected void excluirDependentes(D atual) {
        // por padrão, não há dependentes
    }

    // ------------------------------------------------------------------ apoio às subclasses

    /**
     * Executa uma consulta montada pela subclasse e converte o resultado em DTOs.
     *
     * @param montagem preenche o {@link QueryBuilder} (where, orderBy, join)
     * @return DTOs encontrados
     */
    protected List<D> consultar(MontagemConsulta<E> montagem) {
        return sql(() -> {
            QueryBuilder<E, String> qb = dao.queryBuilder();
            montagem.montar(qb);
            return qb.query().stream().map(paraDTO).toList();
        });
    }

    /**
     * Executa uma consulta montada pela subclasse e devolve o primeiro DTO.
     *
     * @param montagem preenche o {@link QueryBuilder}
     * @return o primeiro DTO, se houver
     */
    protected Optional<D> consultarPrimeiro(MontagemConsulta<E> montagem) {
        return sql(() -> {
            QueryBuilder<E, String> qb = dao.queryBuilder();
            montagem.montar(qb);
            return Optional.ofNullable(qb.queryForFirst()).map(paraDTO);
        });
    }

    /**
     * Embrulha um argumento de consulta num {@link SelectArg} (parâmetro {@code ?} do JDBC), evitando concatenar
     * valores no SQL.
     *
     * @param valor valor do parâmetro
     * @return argumento preparado
     */
    protected static SelectArg arg(Object valor) {
        return new SelectArg(valor);
    }

    /**
     * Devolve o valor ou lança {@link EntidadeNaoEncontradaException}.
     *
     * @param valor    resultado de uma busca
     * @param entidade nome da entidade procurada
     * @param id       id procurado
     * @param <X>      tipo do valor
     * @return o valor presente
     */
    protected static <X> X exigir(Optional<X> valor, String entidade, String id) {
        return valor.orElseThrow(() -> new EntidadeNaoEncontradaException(entidade, id));
    }

    /**
     * Devolve a data de "hoje" segundo o relógio do banco.
     *
     * @return data atual
     */
    protected LocalDate hoje() {
        return LocalDate.now(banco.getRelogio());
    }

    /**
     * Executa código JDBC/ORMLite convertendo {@link SQLException} em {@link PersistenciaException}.
     *
     * @param acao código a executar
     * @param <T>  tipo do resultado
     * @return resultado da ação
     */
    protected <T> T sql(AcaoSql<T> acao) {
        try {
            return acao.executar();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha no banco ao acessar " + nomeEntidade + ": " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ uso interno do pacote

    /**
     * Exclui logicamente um registro já carregado, com verificação e cascata. Deve rodar numa transação.
     */
    void excluirInterno(D atual) {
        verificarExclusao(atual);
        excluirDependentes(atual);
        E entidade = paraEntidade.apply(atual);
        entidade.setExcluido(true);
        entidade.setAtualizadoEm(proximoInstante(atual.atualizadoEm()));
        sql(() -> dao.update(entidade));
        gravadorOutbox.registrar(TipoOperacao.DELETE, paraDTO.apply(entidade));
        LOG.info("{} excluído(a) logicamente: {}", nomeEntidade, atual.id());
    }

    /**
     * Aplica um DTO remoto de tipo verificado em tempo de execução (despacho genérico de {@link Repositorios}).
     */
    boolean aplicarRemotoRegistro(RegistroSincronizavel dto) {
        return aplicarRemoto(classeDTO.cast(dto));
    }

    private E reler(D dto) {
        return sql(() -> dao.queryForId(dto.id()));
    }

    private Instant agora() {
        return banco.getRelogio().instant().truncatedTo(ChronoUnit.MILLIS);
    }

    /** Instante da próxima escrita: agora, mas sempre depois da escrita anterior do mesmo registro. */
    private Instant proximoInstante(Instant anterior) {
        Instant agora = agora();
        if (anterior != null && !agora.isAfter(anterior)) {
            return anterior.truncatedTo(ChronoUnit.MILLIS).plusMillis(1);
        }
        return agora;
    }

    /**
     * Código JDBC que pode lançar {@link SQLException}.
     *
     * @param <T> tipo do resultado
     */
    @FunctionalInterface
    protected interface AcaoSql<T> {
        /**
         * Executa a ação.
         *
         * @return resultado
         * @throws SQLException se o banco falhar
         */
        T executar() throws SQLException;
    }

    /**
     * Preenche um {@link QueryBuilder} (where, orderBy, join).
     *
     * @param <E> entidade consultada
     */
    @FunctionalInterface
    protected interface MontagemConsulta<E> {
        /**
         * Monta a consulta.
         *
         * @param qb consulta a preencher
         * @throws SQLException se uma coluna não existir
         */
        void montar(QueryBuilder<E, String> qb) throws SQLException;
    }
}
