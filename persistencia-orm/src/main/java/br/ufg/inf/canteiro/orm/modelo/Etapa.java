package br.ufg.inf.canteiro.orm.modelo;

import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.orm.persister.LocalDatePersister;
import com.j256.ormlite.dao.ForeignCollection;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.field.ForeignCollectionField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.LocalDate;

/**
 * Etapa de uma obra (tabela {@code etapa}): lado "N" de Obra 1:N Etapa e lado "1" de Etapa 1:N Ocorrência.
 * Também participa da relação N:M Material–Etapa pela associativa {@link Consumo}.
 *
 * <p>O status é derivado do percentual concluído e recalculado pelo repositório a cada gravação.</p>
 */
@DatabaseTable(tableName = Etapa.TABELA)
public class Etapa extends EntidadeBase {

    /** Nome da tabela. */
    public static final String TABELA = "etapa";
    /** Coluna da chave estrangeira para a obra. */
    public static final String COLUNA_OBRA = "obra_id";
    /** Coluna da ordem dentro da obra. */
    public static final String COLUNA_ORDEM = "ordem";

    @DatabaseField(foreign = true, columnName = COLUNA_OBRA, canBeNull = false, index = true,
            columnDefinition = "VARCHAR REFERENCES obra(id)")
    private Obra obra;

    @DatabaseField(columnName = "nome", canBeNull = false)
    private String nome;

    @DatabaseField(columnName = COLUNA_ORDEM, canBeNull = false)
    private int ordem;

    @DatabaseField(columnName = "data_inicio_prevista", canBeNull = false, persisterClass = LocalDatePersister.class)
    private LocalDate dataInicioPrevista;

    @DatabaseField(columnName = "data_fim_prevista", canBeNull = false, persisterClass = LocalDatePersister.class)
    private LocalDate dataFimPrevista;

    @DatabaseField(columnName = "percentual_concluido", canBeNull = false)
    private int percentualConcluido;

    @DatabaseField(columnName = "status", canBeNull = false, dataType = DataType.ENUM_STRING)
    private StatusEtapa status;

    @ForeignCollectionField(eager = false, foreignFieldName = "etapa")
    private ForeignCollection<Ocorrencia> ocorrencias;

    @ForeignCollectionField(eager = false, foreignFieldName = "etapa")
    private ForeignCollection<Consumo> consumos;

    /** Construtor vazio exigido pelo ORMLite. */
    public Etapa() {
    }

    /**
     * Cria uma referência à etapa contendo só o id, para preencher chaves estrangeiras.
     *
     * @param id id da etapa (pode ser nulo)
     * @return etapa com apenas o id, ou {@code null} se o id for nulo
     */
    public static Etapa referencia(String id) {
        if (id == null) {
            return null;
        }
        Etapa etapa = new Etapa();
        etapa.setId(id);
        return etapa;
    }

    /**
     * Devolve a obra da etapa (só o id preenchido, sem auto-refresh).
     *
     * @return obra referenciada
     */
    public Obra getObra() {
        return obra;
    }

    /**
     * Define a obra da etapa.
     *
     * @param obra obra referenciada
     */
    public void setObra(Obra obra) {
        this.obra = obra;
    }

    /**
     * Devolve o id da obra (atalho para {@code getObra().getId()}).
     *
     * @return id da obra, ou {@code null}
     */
    public String getObraId() {
        return idDe(obra);
    }

    /**
     * Devolve o nome da etapa.
     *
     * @return nome
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define o nome da etapa.
     *
     * @param nome nome (3–100)
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Devolve a ordem da etapa na obra.
     *
     * @return ordem ({@code >= 1})
     */
    public int getOrdem() {
        return ordem;
    }

    /**
     * Define a ordem da etapa na obra.
     *
     * @param ordem ordem, única entre as etapas ativas da obra
     */
    public void setOrdem(int ordem) {
        this.ordem = ordem;
    }

    /**
     * Devolve o início previsto.
     *
     * @return data de início prevista
     */
    public LocalDate getDataInicioPrevista() {
        return dataInicioPrevista;
    }

    /**
     * Define o início previsto.
     *
     * @param dataInicioPrevista data de início prevista
     */
    public void setDataInicioPrevista(LocalDate dataInicioPrevista) {
        this.dataInicioPrevista = dataInicioPrevista;
    }

    /**
     * Devolve o fim previsto.
     *
     * @return data de fim prevista
     */
    public LocalDate getDataFimPrevista() {
        return dataFimPrevista;
    }

    /**
     * Define o fim previsto.
     *
     * @param dataFimPrevista data de fim prevista
     */
    public void setDataFimPrevista(LocalDate dataFimPrevista) {
        this.dataFimPrevista = dataFimPrevista;
    }

    /**
     * Devolve o percentual concluído.
     *
     * @return percentual (0–100)
     */
    public int getPercentualConcluido() {
        return percentualConcluido;
    }

    /**
     * Define o percentual concluído.
     *
     * @param percentualConcluido percentual (0–100)
     */
    public void setPercentualConcluido(int percentualConcluido) {
        this.percentualConcluido = percentualConcluido;
    }

    /**
     * Devolve o status gravado (derivado do percentual).
     *
     * @return status da etapa
     */
    public StatusEtapa getStatus() {
        return status;
    }

    /**
     * Define o status. O repositório sobrescreve este valor com o derivado do percentual.
     *
     * @param status status da etapa
     */
    public void setStatus(StatusEtapa status) {
        this.status = status;
    }

    /**
     * Devolve as ocorrências da etapa (lado "N" da relação 1:N), carregadas sob demanda.
     *
     * @return coleção preguiçosa, ou {@code null} se a entidade não veio de um DAO
     */
    public ForeignCollection<Ocorrencia> getOcorrencias() {
        return ocorrencias;
    }

    /**
     * Devolve os consumos de material da etapa (metade da relação N:M), carregados sob demanda.
     *
     * @return coleção preguiçosa, ou {@code null} se a entidade não veio de um DAO
     */
    public ForeignCollection<Consumo> getConsumos() {
        return consumos;
    }
}
