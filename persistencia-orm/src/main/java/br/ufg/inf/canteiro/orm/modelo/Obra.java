package br.ufg.inf.canteiro.orm.modelo;

import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.orm.persister.LocalDatePersister;
import com.j256.ormlite.dao.ForeignCollection;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.field.ForeignCollectionField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.LocalDate;

/**
 * Obra de construção (tabela {@code obra}).
 *
 * <p>Lado "1" de duas relações: Obra 1:N Etapa e Obra 1:N Alocação (metade da N:M Funcionário–Obra), ambas
 * navegáveis por {@link ForeignCollection} preguiçosa. O alvará (1:1) fica na tabela {@code alvara}, que aponta
 * para a obra. As coleções só são preenchidas em entidades lidas por um DAO e incluem registros excluídos
 * logicamente; para listagens use os repositórios, que filtram os excluídos.</p>
 */
@DatabaseTable(tableName = Obra.TABELA)
public class Obra extends EntidadeBase {

    /** Nome da tabela. */
    public static final String TABELA = "obra";
    /** Coluna do nome. */
    public static final String COLUNA_NOME = "nome";
    /** Coluna do status. */
    public static final String COLUNA_STATUS = "status";

    @DatabaseField(columnName = COLUNA_NOME, canBeNull = false)
    private String nome;

    @DatabaseField(columnName = "endereco", canBeNull = false)
    private String endereco;

    @DatabaseField(columnName = "cidade", canBeNull = false)
    private String cidade;

    @DatabaseField(columnName = "uf", canBeNull = false)
    private String uf;

    @DatabaseField(columnName = "responsavel_tecnico")
    private String responsavelTecnico;

    @DatabaseField(columnName = "data_inicio", canBeNull = false, persisterClass = LocalDatePersister.class)
    private LocalDate dataInicio;

    @DatabaseField(columnName = "data_prevista_fim", canBeNull = false, persisterClass = LocalDatePersister.class)
    private LocalDate dataPrevistaFim;

    @DatabaseField(columnName = COLUNA_STATUS, canBeNull = false, dataType = DataType.ENUM_STRING)
    private StatusObra status;

    @ForeignCollectionField(eager = false, foreignFieldName = "obra")
    private ForeignCollection<Etapa> etapas;

    @ForeignCollectionField(eager = false, foreignFieldName = "obra")
    private ForeignCollection<Alocacao> alocacoes;

    /** Construtor vazio exigido pelo ORMLite. */
    public Obra() {
    }

    /**
     * Cria uma referência à obra contendo só o id, para preencher chaves estrangeiras.
     *
     * @param id id da obra (pode ser nulo)
     * @return obra com apenas o id, ou {@code null} se o id for nulo
     */
    public static Obra referencia(String id) {
        if (id == null) {
            return null;
        }
        Obra obra = new Obra();
        obra.setId(id);
        return obra;
    }

    /**
     * Devolve o nome da obra.
     *
     * @return nome
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define o nome da obra.
     *
     * @param nome nome (3–120)
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Devolve o endereço.
     *
     * @return endereço
     */
    public String getEndereco() {
        return endereco;
    }

    /**
     * Define o endereço.
     *
     * @param endereco endereço (até 200)
     */
    public void setEndereco(String endereco) {
        this.endereco = endereco;
    }

    /**
     * Devolve a cidade.
     *
     * @return cidade
     */
    public String getCidade() {
        return cidade;
    }

    /**
     * Define a cidade.
     *
     * @param cidade cidade (até 80)
     */
    public void setCidade(String cidade) {
        this.cidade = cidade;
    }

    /**
     * Devolve a sigla da UF.
     *
     * @return UF (ex.: {@code GO})
     */
    public String getUf() {
        return uf;
    }

    /**
     * Define a sigla da UF.
     *
     * @param uf UF em duas letras maiúsculas
     */
    public void setUf(String uf) {
        this.uf = uf;
    }

    /**
     * Devolve o responsável técnico.
     *
     * @return nome do engenheiro responsável, ou {@code null}
     */
    public String getResponsavelTecnico() {
        return responsavelTecnico;
    }

    /**
     * Define o responsável técnico.
     *
     * @param responsavelTecnico nome do engenheiro (opcional)
     */
    public void setResponsavelTecnico(String responsavelTecnico) {
        this.responsavelTecnico = responsavelTecnico;
    }

    /**
     * Devolve a data de início.
     *
     * @return data de início
     */
    public LocalDate getDataInicio() {
        return dataInicio;
    }

    /**
     * Define a data de início.
     *
     * @param dataInicio data de início
     */
    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }

    /**
     * Devolve a data prevista de fim.
     *
     * @return data prevista de fim
     */
    public LocalDate getDataPrevistaFim() {
        return dataPrevistaFim;
    }

    /**
     * Define a data prevista de fim.
     *
     * @param dataPrevistaFim data prevista de fim ({@code >= dataInicio})
     */
    public void setDataPrevistaFim(LocalDate dataPrevistaFim) {
        this.dataPrevistaFim = dataPrevistaFim;
    }

    /**
     * Devolve o status.
     *
     * @return status da obra
     */
    public StatusObra getStatus() {
        return status;
    }

    /**
     * Define o status.
     *
     * @param status status da obra
     */
    public void setStatus(StatusObra status) {
        this.status = status;
    }

    /**
     * Devolve as etapas da obra (lado "N" da relação 1:N), carregadas sob demanda.
     *
     * @return coleção preguiçosa, ou {@code null} se a entidade não veio de um DAO
     */
    public ForeignCollection<Etapa> getEtapas() {
        return etapas;
    }

    /**
     * Devolve as alocações de funcionários nesta obra (metade da relação N:M), carregadas sob demanda.
     *
     * @return coleção preguiçosa, ou {@code null} se a entidade não veio de um DAO
     */
    public ForeignCollection<Alocacao> getAlocacoes() {
        return alocacoes;
    }
}
