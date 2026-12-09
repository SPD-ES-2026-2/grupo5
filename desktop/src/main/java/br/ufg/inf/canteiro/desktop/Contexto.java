package br.ufg.inf.canteiro.desktop;

import br.ufg.inf.canteiro.desktop.service.AlocacaoService;
import br.ufg.inf.canteiro.desktop.service.AlvaraService;
import br.ufg.inf.canteiro.desktop.service.ConsumoService;
import br.ufg.inf.canteiro.desktop.service.EtapaService;
import br.ufg.inf.canteiro.desktop.service.FuncionarioService;
import br.ufg.inf.canteiro.desktop.service.MaterialService;
import br.ufg.inf.canteiro.desktop.service.ObraService;
import br.ufg.inf.canteiro.desktop.service.OcorrenciaService;
import br.ufg.inf.canteiro.desktop.service.ResumoService;
import br.ufg.inf.canteiro.desktop.sync.MonitorRecebimentos;
import br.ufg.inf.canteiro.desktop.sync.PublicadorOutbox;
import br.ufg.inf.canteiro.desktop.sync.PublicadorRedis;
import br.ufg.inf.canteiro.desktop.sync.PublicadorRedisLettuce;
import br.ufg.inf.canteiro.desktop.util.Navegacao;
import br.ufg.inf.canteiro.desktop.util.Tarefas;
import br.ufg.inf.canteiro.orm.Banco;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.time.Clock;
import java.time.ZoneId;
import java.util.Objects;

/**
 * Raiz de composição do desktop: cria, uma única vez, o banco, os repositórios, os services, o publicador do
 * outbox, o executor de tarefas e a navegação, e fabrica os controllers das telas injetando este contexto
 * (usado como <i>controller factory</i> do {@code FXMLLoader}).
 */
public class Contexto implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(Contexto.class);

    private final Clock relogio;
    private final Banco banco;
    private final Repositorios repositorios;
    private final ObraService obras;
    private final AlvaraService alvaras;
    private final EtapaService etapas;
    private final OcorrenciaService ocorrencias;
    private final FuncionarioService funcionarios;
    private final AlocacaoService alocacoes;
    private final MaterialService materiais;
    private final ConsumoService consumos;
    private final ResumoService resumos;
    private final PublicadorOutbox publicador;
    private final MonitorRecebimentos recebimentos;
    private final Tarefas tarefas;
    private final Navegacao navegacao;

    /**
     * Monta o contexto sobre um banco já aberto.
     *
     * @param banco   banco SQLite (o contexto passa a ser responsável por fechá-lo)
     * @param redis   cliente Redis usado pelo publicador do outbox
     * @param relogio relógio da aplicação
     */
    public Contexto(Banco banco, PublicadorRedis redis, Clock relogio) {
        this.banco = Objects.requireNonNull(banco, "banco");
        this.relogio = Objects.requireNonNull(relogio, "relogio");
        this.repositorios = new Repositorios(banco);
        this.obras = new ObraService(repositorios, relogio);
        this.alvaras = new AlvaraService(repositorios, relogio);
        this.etapas = new EtapaService(repositorios, relogio);
        this.ocorrencias = new OcorrenciaService(repositorios);
        this.funcionarios = new FuncionarioService(repositorios, relogio);
        this.alocacoes = new AlocacaoService(repositorios, relogio);
        this.materiais = new MaterialService(repositorios);
        this.consumos = new ConsumoService(repositorios);
        this.resumos = new ResumoService(repositorios, relogio);
        this.publicador = new PublicadorOutbox(repositorios.outbox(), redis, relogio);
        this.recebimentos = new MonitorRecebimentos(repositorios.recebimentos(), relogio.instant());
        this.tarefas = new Tarefas();
        this.navegacao = new Navegacao(this::criarController);
    }

    /**
     * Cria o contexto de produção: banco em {@code -Dcanteiro.db.url} (ou {@code ~/.canteiro/canteiro.sqlite}),
     * Redis em {@code -Dcanteiro.redis.url} (ou {@code redis://localhost:6379}) e relógio do sistema.
     *
     * @return contexto pronto (publicador ainda parado)
     */
    public static Contexto padrao() {
        Clock relogio = Clock.system(ZoneId.systemDefault());
        Banco banco = new Banco(Banco.urlConfigurada(), relogio);
        return new Contexto(banco, new PublicadorRedisLettuce(), relogio);
    }

    /**
     * Fabrica o controller de uma tela: usa o construtor que recebe {@link Contexto} ou, na falta dele, o
     * construtor sem argumentos.
     *
     * @param tipo classe do controller declarada no FXML
     * @return instância do controller
     * @throws IllegalStateException se o controller não puder ser criado
     */
    public Object criarController(Class<?> tipo) {
        try {
            for (Constructor<?> construtor : tipo.getConstructors()) {
                if (construtor.getParameterCount() == 1 && construtor.getParameterTypes()[0] == Contexto.class) {
                    return construtor.newInstance(this);
                }
            }
            return tipo.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Não foi possível criar o controller " + tipo.getName(), e);
        }
    }

    /**
     * Relógio da aplicação (define "hoje" e "agora").
     *
     * @return relógio
     */
    public Clock relogio() {
        return relogio;
    }

    /**
     * URL do banco SQLite em uso.
     *
     * @return URL JDBC
     */
    public String urlBanco() {
        return banco.getUrl();
    }

    /**
     * Service de obras.
     *
     * @return service
     */
    public ObraService obras() {
        return obras;
    }

    /**
     * Service de alvarás.
     *
     * @return service
     */
    public AlvaraService alvaras() {
        return alvaras;
    }

    /**
     * Service de etapas.
     *
     * @return service
     */
    public EtapaService etapas() {
        return etapas;
    }

    /**
     * Service de ocorrências.
     *
     * @return service
     */
    public OcorrenciaService ocorrencias() {
        return ocorrencias;
    }

    /**
     * Service de funcionários.
     *
     * @return service
     */
    public FuncionarioService funcionarios() {
        return funcionarios;
    }

    /**
     * Service de alocações.
     *
     * @return service
     */
    public AlocacaoService alocacoes() {
        return alocacoes;
    }

    /**
     * Service de materiais.
     *
     * @return service
     */
    public MaterialService materiais() {
        return materiais;
    }

    /**
     * Service de consumos.
     *
     * @return service
     */
    public ConsumoService consumos() {
        return consumos;
    }

    /**
     * Service de resumos (painel).
     *
     * @return service
     */
    public ResumoService resumos() {
        return resumos;
    }

    /**
     * Publicador do outbox (barra de sincronização).
     *
     * @return publicador
     */
    public PublicadorOutbox publicador() {
        return publicador;
    }

    /**
     * Monitor das alterações recebidas do escritório (aviso na janela principal).
     *
     * @return monitor
     */
    public MonitorRecebimentos recebimentos() {
        return recebimentos;
    }

    /**
     * Executor de tarefas em segundo plano.
     *
     * @return executor
     */
    public Tarefas tarefas() {
        return tarefas;
    }

    /**
     * Navegação entre telas.
     *
     * @return navegação
     */
    public Navegacao navegacao() {
        return navegacao;
    }

    /**
     * Para o publicador, a thread de tarefas e fecha o banco.
     */
    @Override
    public void close() {
        try {
            publicador.close();
        } catch (RuntimeException e) {
            LOG.warn("Falha ao parar o publicador do outbox", e);
        }
        tarefas.close();
        banco.close();
    }
}
