package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.orm.Banco;
import br.ufg.inf.canteiro.orm.outbox.GravadorOutbox;
import br.ufg.inf.canteiro.orm.outbox.RepositorioOutbox;
import br.ufg.inf.canteiro.orm.sincronizacao.RepositorioRecebimentos;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;

/**
 * Fachada que cria e liga todos os repositórios sobre um mesmo {@link Banco}: é o que o desktop e o integrador
 * instanciam.
 *
 * <pre>{@code
 * Banco banco = new Banco();                       // ~/.canteiro/canteiro.sqlite ou -Dcanteiro.db.url
 * Repositorios repos = new Repositorios(banco);
 * ObraDTO obra = repos.obras().inserir(novaObra);  // valida, grava e registra o evento no outbox
 * List<EtapaDTO> etapas = repos.etapas().listarPorObra(obra.id());
 * }</pre>
 *
 * <p>Os repositórios não guardam estado além do DAO; a instância pode ser compartilhada entre threads.</p>
 */
public class Repositorios {

    private final Banco banco;
    private final GravadorOutbox gravadorOutbox;
    private final RepositorioOutbox outbox;
    private final RepositorioObra obras;
    private final RepositorioAlvara alvaras;
    private final RepositorioEtapa etapas;
    private final RepositorioOcorrencia ocorrencias;
    private final RepositorioFuncionario funcionarios;
    private final RepositorioAlocacao alocacoes;
    private final RepositorioMaterial materiais;
    private final RepositorioConsumo consumos;
    private final RepositorioRecebimentos recebimentos;
    private final Map<String, RepositorioBase<?, ?>> porNome = new LinkedHashMap<>();

    /**
     * Cria todos os repositórios sobre o banco informado.
     *
     * @param banco banco SQLite aberto
     */
    public Repositorios(Banco banco) {
        this.banco = Objects.requireNonNull(banco, "banco");
        this.gravadorOutbox = new GravadorOutbox(banco);
        this.outbox = new RepositorioOutbox(banco);
        this.recebimentos = new RepositorioRecebimentos(banco);
        this.obras = registrar(new RepositorioObra(this));
        this.alvaras = registrar(new RepositorioAlvara(this));
        this.etapas = registrar(new RepositorioEtapa(this));
        this.ocorrencias = registrar(new RepositorioOcorrencia(this));
        this.funcionarios = registrar(new RepositorioFuncionario(this));
        this.alocacoes = registrar(new RepositorioAlocacao(this));
        this.materiais = registrar(new RepositorioMaterial(this));
        this.consumos = registrar(new RepositorioConsumo(this));
    }

    /**
     * Devolve o banco em uso.
     *
     * @return banco
     */
    public Banco banco() {
        return banco;
    }

    /**
     * Devolve o gravador do outbox usado por todos os repositórios.
     *
     * @return gravador do outbox
     */
    public GravadorOutbox gravadorOutbox() {
        return gravadorOutbox;
    }

    /**
     * Devolve o repositório do outbox (usado pelo {@code PublicadorOutbox}).
     *
     * @return repositório do outbox
     */
    public RepositorioOutbox outbox() {
        return outbox;
    }

    /**
     * Devolve o repositório de obras.
     *
     * @return repositório de obras
     */
    public RepositorioObra obras() {
        return obras;
    }

    /**
     * Devolve o repositório de alvarás.
     *
     * @return repositório de alvarás
     */
    public RepositorioAlvara alvaras() {
        return alvaras;
    }

    /**
     * Devolve o repositório de etapas.
     *
     * @return repositório de etapas
     */
    public RepositorioEtapa etapas() {
        return etapas;
    }

    /**
     * Devolve o repositório de ocorrências.
     *
     * @return repositório de ocorrências
     */
    public RepositorioOcorrencia ocorrencias() {
        return ocorrencias;
    }

    /**
     * Devolve o repositório de funcionários.
     *
     * @return repositório de funcionários
     */
    public RepositorioFuncionario funcionarios() {
        return funcionarios;
    }

    /**
     * Devolve o repositório de alocações.
     *
     * @return repositório de alocações
     */
    public RepositorioAlocacao alocacoes() {
        return alocacoes;
    }

    /**
     * Devolve o repositório de materiais.
     *
     * @return repositório de materiais
     */
    public RepositorioMaterial materiais() {
        return materiais;
    }

    /**
     * Devolve o repositório de consumos.
     *
     * @return repositório de consumos
     */
    public RepositorioConsumo consumos() {
        return consumos;
    }

    /**
     * Alterações vindas do escritório que o integrador já aplicou neste banco.
     *
     * @return repositório de recebimentos
     */
    public RepositorioRecebimentos recebimentos() {
        return recebimentos;
    }

    /**
     * Devolve o repositório de uma entidade pelo nome usado nos eventos.
     *
     * @param nomeEntidade um dos nomes de {@link NomesEntidade} (ex.: {@code "Etapa"})
     * @return repositório correspondente
     * @throws IllegalArgumentException se o nome for desconhecido
     */
    public RepositorioBase<?, ?> porEntidade(String nomeEntidade) {
        RepositorioBase<?, ?> repositorio = porNome.get(nomeEntidade);
        if (repositorio == null) {
            throw new IllegalArgumentException("Entidade desconhecida: " + nomeEntidade);
        }
        return repositorio;
    }

    /**
     * Executa várias operações de repositório numa única transação (tudo ou nada), com os eventos do outbox
     * incluídos. Atalho para {@link Banco#emTransacao(Callable)}.
     *
     * @param operacao operações a executar
     * @param <T>      tipo do resultado
     * @return resultado da operação
     */
    public <T> T emTransacao(Callable<T> operacao) {
        return banco.emTransacao(operacao);
    }

    /**
     * Aplica um registro remoto escolhendo o repositório pelo tipo do DTO (<b>uso do integrador</b>).
     * Ver {@link RepositorioBase#aplicarRemoto(RegistroSincronizavel)}.
     *
     * @param dto DTO de qualquer uma das 8 entidades
     * @return {@code true} se aplicado; {@code false} se descartado pelo LWW
     * @throws IllegalArgumentException se o tipo do DTO for desconhecido
     */
    public boolean aplicarRemoto(RegistroSincronizavel dto) {
        Objects.requireNonNull(dto, "dto");
        return porEntidade(NomesEntidade.nomeDe(dto)).aplicarRemotoRegistro(dto);
    }

    /**
     * Aplica o registro contido num evento remoto (<b>uso do integrador</b>, eventos com origem {@code BD2}).
     *
     * @param evento evento recebido do canal
     * @return {@code true} se aplicado; {@code false} se descartado pelo LWW
     */
    public boolean aplicarRemoto(EventoSincronizacao evento) {
        Objects.requireNonNull(evento, "evento");
        return aplicarRemoto(evento.dados());
    }

    private <R extends RepositorioBase<?, ?>> R registrar(R repositorio) {
        porNome.put(repositorio.getNomeEntidade(), repositorio);
        return repositorio;
    }
}
