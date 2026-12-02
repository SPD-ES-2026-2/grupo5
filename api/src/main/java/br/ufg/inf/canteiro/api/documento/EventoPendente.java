package br.ufg.inf.canteiro.api.documento;

import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Evento de sincronização cuja publicação no Redis falhou (coleção {@code outbox}).
 *
 * <p>Guarda o JSON exato do evento (mesmo {@code eventId}), para que o reenvio seja idempotente do ponto de
 * vista do integrador. É removido quando a publicação finalmente dá certo.</p>
 */
@Document("outbox")
public class EventoPendente {

    @Id
    private String eventId;
    private String entidade;
    private String operacao;
    private String json;
    private Instant criadoEm;
    private int tentativas;
    private Instant ultimaTentativa;
    private String ultimoErro;

    /**
     * Construtor vazio exigido pelo Spring Data.
     */
    public EventoPendente() {
        // usado pelo Spring Data
    }

    /**
     * Cria o registro pendente a partir de um evento que não pôde ser publicado.
     *
     * @param evento evento a guardar
     * @param erro   mensagem do erro de publicação
     * @param agora  instante da falha
     * @return registro pronto para gravar no outbox
     */
    public static EventoPendente de(EventoSincronizacao evento, String erro, Instant agora) {
        EventoPendente pendente = new EventoPendente();
        pendente.eventId = evento.eventId();
        pendente.entidade = evento.entity();
        pendente.operacao = evento.operation().name();
        pendente.json = evento.paraJson();
        pendente.criadoEm = agora;
        pendente.tentativas = 1;
        pendente.ultimaTentativa = agora;
        pendente.ultimoErro = erro;
        return pendente;
    }

    /**
     * Registra mais uma tentativa de publicação que falhou.
     *
     * @param erro  mensagem do erro
     * @param agora instante da tentativa
     */
    public void registrarFalha(String erro, Instant agora) {
        this.tentativas++;
        this.ultimaTentativa = agora;
        this.ultimoErro = erro;
    }

    /**
     * Devolve o identificador do evento (também {@code _id} no outbox).
     *
     * @return {@code eventId}
     */
    public String getEventId() {
        return eventId;
    }

    /**
     * Define o identificador do evento.
     *
     * @param eventId {@code eventId}
     */
    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    /**
     * Devolve o nome da entidade do evento.
     *
     * @return entidade (ex.: {@code Obra})
     */
    public String getEntidade() {
        return entidade;
    }

    /**
     * Define o nome da entidade do evento.
     *
     * @param entidade entidade
     */
    public void setEntidade(String entidade) {
        this.entidade = entidade;
    }

    /**
     * Devolve a operação do evento.
     *
     * @return operação ({@code CREATE}, {@code UPDATE} ou {@code DELETE})
     */
    public String getOperacao() {
        return operacao;
    }

    /**
     * Define a operação do evento.
     *
     * @param operacao operação
     */
    public void setOperacao(String operacao) {
        this.operacao = operacao;
    }

    /**
     * Devolve o JSON completo do evento, exatamente como será publicado.
     *
     * @return JSON do evento
     */
    public String getJson() {
        return json;
    }

    /**
     * Define o JSON completo do evento.
     *
     * @param json JSON do evento
     */
    public void setJson(String json) {
        this.json = json;
    }

    /**
     * Devolve quando o evento entrou no outbox.
     *
     * @return instante da primeira falha
     */
    public Instant getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define quando o evento entrou no outbox.
     *
     * @param criadoEm instante da primeira falha
     */
    public void setCriadoEm(Instant criadoEm) {
        this.criadoEm = criadoEm;
    }

    /**
     * Devolve o número de tentativas de publicação já feitas.
     *
     * @return tentativas
     */
    public int getTentativas() {
        return tentativas;
    }

    /**
     * Define o número de tentativas.
     *
     * @param tentativas tentativas
     */
    public void setTentativas(int tentativas) {
        this.tentativas = tentativas;
    }

    /**
     * Devolve o instante da última tentativa.
     *
     * @return instante da última tentativa
     */
    public Instant getUltimaTentativa() {
        return ultimaTentativa;
    }

    /**
     * Define o instante da última tentativa.
     *
     * @param ultimaTentativa instante da última tentativa
     */
    public void setUltimaTentativa(Instant ultimaTentativa) {
        this.ultimaTentativa = ultimaTentativa;
    }

    /**
     * Devolve a mensagem do último erro de publicação.
     *
     * @return mensagem do erro
     */
    public String getUltimoErro() {
        return ultimoErro;
    }

    /**
     * Define a mensagem do último erro de publicação.
     *
     * @param ultimoErro mensagem do erro
     */
    public void setUltimoErro(String ultimoErro) {
        this.ultimoErro = ultimoErro;
    }
}
