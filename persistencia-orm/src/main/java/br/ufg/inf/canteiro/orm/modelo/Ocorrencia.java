package br.ufg.inf.canteiro.orm.modelo;

import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dominio.TipoOcorrencia;
import br.ufg.inf.canteiro.orm.persister.InstantPersister;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.Instant;

/**
 * Ocorrência registrada numa etapa (tabela {@code ocorrencia}): lado "N" de Etapa 1:N Ocorrência.
 */
@DatabaseTable(tableName = Ocorrencia.TABELA)
public class Ocorrencia extends EntidadeBase {

    /** Nome da tabela. */
    public static final String TABELA = "ocorrencia";
    /** Coluna da chave estrangeira para a etapa. */
    public static final String COLUNA_ETAPA = "etapa_id";
    /** Coluna do instante da ocorrência. */
    public static final String COLUNA_DATA_HORA = "data_hora";

    @DatabaseField(foreign = true, columnName = COLUNA_ETAPA, canBeNull = false, index = true,
            columnDefinition = "VARCHAR REFERENCES etapa(id)")
    private Etapa etapa;

    @DatabaseField(columnName = COLUNA_DATA_HORA, canBeNull = false, persisterClass = InstantPersister.class)
    private Instant dataHora;

    @DatabaseField(columnName = "tipo", canBeNull = false, dataType = DataType.ENUM_STRING)
    private TipoOcorrencia tipo;

    @DatabaseField(columnName = "gravidade", canBeNull = false, dataType = DataType.ENUM_STRING)
    private Gravidade gravidade;

    @DatabaseField(columnName = "descricao", canBeNull = false, dataType = DataType.LONG_STRING)
    private String descricao;

    @DatabaseField(columnName = "impacto_dias", canBeNull = false)
    private int impactoDias;

    /** Construtor vazio exigido pelo ORMLite. */
    public Ocorrencia() {
    }

    /**
     * Devolve a etapa da ocorrência (só o id preenchido, sem auto-refresh).
     *
     * @return etapa referenciada
     */
    public Etapa getEtapa() {
        return etapa;
    }

    /**
     * Define a etapa da ocorrência.
     *
     * @param etapa etapa referenciada
     */
    public void setEtapa(Etapa etapa) {
        this.etapa = etapa;
    }

    /**
     * Devolve o id da etapa (atalho para {@code getEtapa().getId()}).
     *
     * @return id da etapa, ou {@code null}
     */
    public String getEtapaId() {
        return idDe(etapa);
    }

    /**
     * Devolve o instante em que a ocorrência aconteceu.
     *
     * @return instante (UTC)
     */
    public Instant getDataHora() {
        return dataHora;
    }

    /**
     * Define o instante em que a ocorrência aconteceu.
     *
     * @param dataHora instante (UTC), não futuro
     */
    public void setDataHora(Instant dataHora) {
        this.dataHora = dataHora;
    }

    /**
     * Devolve o tipo da ocorrência.
     *
     * @return tipo
     */
    public TipoOcorrencia getTipo() {
        return tipo;
    }

    /**
     * Define o tipo da ocorrência.
     *
     * @param tipo tipo
     */
    public void setTipo(TipoOcorrencia tipo) {
        this.tipo = tipo;
    }

    /**
     * Devolve a gravidade.
     *
     * @return gravidade
     */
    public Gravidade getGravidade() {
        return gravidade;
    }

    /**
     * Define a gravidade.
     *
     * @param gravidade gravidade
     */
    public void setGravidade(Gravidade gravidade) {
        this.gravidade = gravidade;
    }

    /**
     * Devolve a descrição.
     *
     * @return descrição
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * Define a descrição.
     *
     * @param descricao descrição (5–1000)
     */
    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Devolve o impacto no prazo, em dias.
     *
     * @return dias de impacto ({@code >= 0})
     */
    public int getImpactoDias() {
        return impactoDias;
    }

    /**
     * Define o impacto no prazo, em dias.
     *
     * @param impactoDias dias de impacto ({@code >= 0})
     */
    public void setImpactoDias(int impactoDias) {
        this.impactoDias = impactoDias;
    }
}
