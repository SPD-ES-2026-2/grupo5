package br.ufg.inf.canteiro.comum.evento;

import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.json.GsonFactory;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento de sincronização publicado no canal {@link CanalRedis#CRUD}.
 *
 * <p>Mantém os campos do {@code CrudOperation} do tutorial da disciplina e acrescenta {@code eventId}
 * (chave de idempotência) e {@code schemaVersion}. O campo {@code data} é um <em>texto</em> com o JSON do DTO
 * completo, como no tutorial.</p>
 *
 * @param eventId       identificador único do evento (UUID)
 * @param entity        nome da entidade (ver {@link NomesEntidade})
 * @param operation     operação de CRUD
 * @param source        banco de origem da escrita
 * @param data          JSON do DTO; em {@code DELETE}, o DTO com {@code excluido = true}
 * @param timestamp     instante em que o evento foi criado (UTC)
 * @param schemaVersion versão do formato do evento
 */
public record EventoSincronizacao(String eventId, String entity, TipoOperacao operation, Origem source,
                                  String data, Instant timestamp, int schemaVersion) {

    /** Versão atual do formato do evento. */
    public static final int VERSAO_ESQUEMA_ATUAL = 1;

    /**
     * Valida os campos obrigatórios.
     *
     * @param eventId       identificador do evento
     * @param entity        nome da entidade
     * @param operation     operação
     * @param source        origem
     * @param data          JSON do DTO
     * @param timestamp     instante do evento
     * @param schemaVersion versão do formato
     */
    public EventoSincronizacao {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(timestamp, "timestamp");
        if (!NomesEntidade.valido(entity)) {
            throw new IllegalArgumentException("Entidade desconhecida no evento: " + entity);
        }
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion inválido: " + schemaVersion);
        }
    }

    /**
     * Cria um evento para uma escrita feita localmente, com {@code eventId} novo.
     *
     * @param operacao operação realizada
     * @param origem   banco onde a escrita aconteceu
     * @param dto      estado completo do registro após a escrita
     * @param agora    instante do evento
     * @return evento pronto para publicar ou gravar no outbox
     * @throws IllegalArgumentException se for {@code DELETE} e o DTO não estiver marcado como excluído
     */
    public static EventoSincronizacao criar(TipoOperacao operacao, Origem origem,
                                            RegistroSincronizavel dto, Instant agora) {
        Objects.requireNonNull(dto, "dto");
        if (operacao == TipoOperacao.DELETE && !dto.excluido()) {
            throw new IllegalArgumentException("Evento DELETE exige o DTO com excluido = true");
        }
        return new EventoSincronizacao(UUID.randomUUID().toString(), NomesEntidade.nomeDe(dto), operacao, origem,
                GsonFactory.padrao().toJson(dto), agora, VERSAO_ESQUEMA_ATUAL);
    }

    /**
     * Desserializa o DTO carregado no campo {@code data}, conforme a entidade do evento.
     *
     * @return o DTO (ex.: {@code EtapaDTO} quando {@code entity = "Etapa"})
     */
    public RegistroSincronizavel dados() {
        return GsonFactory.padrao().fromJson(data, NomesEntidade.classeDTO(entity));
    }

    /**
     * Desserializa o DTO carregado no campo {@code data} para o tipo indicado.
     *
     * @param tipo classe esperada do DTO
     * @param <T>  tipo do DTO
     * @return o DTO
     * @throws IllegalArgumentException se o tipo não corresponder à entidade do evento
     */
    public <T extends RegistroSincronizavel> T dados(Class<T> tipo) {
        if (!NomesEntidade.classeDTO(entity).equals(tipo)) {
            throw new IllegalArgumentException("Evento de " + entity + " não contém " + tipo.getSimpleName());
        }
        return GsonFactory.padrao().fromJson(data, tipo);
    }

    /**
     * Serializa o evento em JSON (formato publicado no Redis e gravado no outbox).
     *
     * @return JSON do evento
     */
    public String paraJson() {
        return GsonFactory.padrao().toJson(this);
    }

    /**
     * Lê um evento a partir do JSON publicado no Redis.
     *
     * @param json texto recebido
     * @return evento
     * @throws IllegalArgumentException se o JSON estiver malformado ou faltar campo obrigatório
     */
    public static EventoSincronizacao deJson(String json) {
        try {
            EventoSincronizacao evento = GsonFactory.padrao().fromJson(json, EventoSincronizacao.class);
            if (evento == null) {
                throw new IllegalArgumentException("Evento vazio");
            }
            return evento;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (RuntimeException e) {
            // o Gson embrulha exceções do construtor do record (campo obrigatório ausente) e de JSON malformado
            Throwable causa = e.getCause() != null ? e.getCause() : e;
            throw new IllegalArgumentException("Evento inválido: " + causa.getMessage(), e);
        }
    }
}
