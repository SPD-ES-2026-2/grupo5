package br.ufg.inf.canteiro.orm.modelo;

import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import br.ufg.inf.canteiro.orm.persister.InstantPersister;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.Instant;

/**
 * Evento de sincronização pendente de publicação (tabela {@code outbox}), padrão <i>Transactional Outbox</i>.
 *
 * <p>É gravado na mesma transação da escrita da entidade. O {@code id} é o {@code eventId} do evento e o
 * {@code payload} é o JSON completo do {@link EventoSincronizacao}, pronto para o {@code PUBLISH}.
 * Não é sincronizável, por isso não estende {@link EntidadeBase}.</p>
 */
@DatabaseTable(tableName = RegistroOutbox.TABELA)
public class RegistroOutbox {

    /** Nome da tabela. */
    public static final String TABELA = "outbox";
    /** Coluna do instante de gravação. */
    public static final String COLUNA_CRIADO_EM = "criado_em";
    /** Coluna do instante de publicação ({@code NULL} = pendente). */
    public static final String COLUNA_PUBLICADO_EM = "publicado_em";

    @DatabaseField(id = true, columnName = "id")
    private String id;

    @DatabaseField(columnName = "entidade", canBeNull = false)
    private String entidade;

    @DatabaseField(columnName = "operacao", canBeNull = false, dataType = DataType.ENUM_STRING)
    private TipoOperacao operacao;

    @DatabaseField(columnName = "payload", canBeNull = false, dataType = DataType.LONG_STRING)
    private String payload;

    @DatabaseField(columnName = COLUNA_CRIADO_EM, canBeNull = false, index = true,
            persisterClass = InstantPersister.class)
    private Instant criadoEm;

    @DatabaseField(columnName = COLUNA_PUBLICADO_EM, persisterClass = InstantPersister.class)
    private Instant publicadoEm;

    @DatabaseField(columnName = "tentativas", canBeNull = false, defaultValue = "0")
    private int tentativas;

    /** Construtor vazio exigido pelo ORMLite. */
    public RegistroOutbox() {
    }

    /**
     * Devolve o id do registro, igual ao {@code eventId} do evento.
     *
     * @return id (UUID)
     */
    public String getId() {
        return id;
    }

    /**
     * Define o id do registro.
     *
     * @param id {@code eventId} do evento
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Devolve o nome da entidade do evento (ex.: {@code Obra}).
     *
     * @return nome da entidade
     */
    public String getEntidade() {
        return entidade;
    }

    /**
     * Define o nome da entidade do evento.
     *
     * @param entidade nome da entidade
     */
    public void setEntidade(String entidade) {
        this.entidade = entidade;
    }

    /**
     * Devolve a operação do evento.
     *
     * @return operação
     */
    public TipoOperacao getOperacao() {
        return operacao;
    }

    /**
     * Define a operação do evento.
     *
     * @param operacao operação
     */
    public void setOperacao(TipoOperacao operacao) {
        this.operacao = operacao;
    }

    /**
     * Devolve o JSON completo do evento, pronto para publicar.
     *
     * @return payload JSON
     */
    public String getPayload() {
        return payload;
    }

    /**
     * Define o JSON do evento.
     *
     * @param payload payload JSON
     */
    public void setPayload(String payload) {
        this.payload = payload;
    }

    /**
     * Desserializa o payload.
     *
     * @return evento contido no payload
     * @throws IllegalArgumentException se o JSON for inválido
     */
    public EventoSincronizacao evento() {
        return EventoSincronizacao.deJson(payload);
    }

    /**
     * Devolve o instante em que o registro foi gravado.
     *
     * @return instante de gravação
     */
    public Instant getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define o instante de gravação.
     *
     * @param criadoEm instante de gravação
     */
    public void setCriadoEm(Instant criadoEm) {
        this.criadoEm = criadoEm;
    }

    /**
     * Devolve o instante da publicação.
     *
     * @return instante da publicação, ou {@code null} se pendente
     */
    public Instant getPublicadoEm() {
        return publicadoEm;
    }

    /**
     * Define o instante da publicação.
     *
     * @param publicadoEm instante da publicação
     */
    public void setPublicadoEm(Instant publicadoEm) {
        this.publicadoEm = publicadoEm;
    }

    /**
     * Indica se o evento ainda não foi publicado.
     *
     * @return {@code true} se pendente
     */
    public boolean isPendente() {
        return publicadoEm == null;
    }

    /**
     * Devolve o número de falhas de publicação.
     *
     * @return tentativas que falharam
     */
    public int getTentativas() {
        return tentativas;
    }

    /**
     * Define o número de falhas de publicação.
     *
     * @param tentativas tentativas que falharam
     */
    public void setTentativas(int tentativas) {
        this.tentativas = tentativas;
    }

    /**
     * Representação curta para logs.
     *
     * @return operação, entidade e id
     */
    @Override
    public String toString() {
        return "RegistroOutbox[" + operacao + " " + entidade + " " + id + "]";
    }
}
