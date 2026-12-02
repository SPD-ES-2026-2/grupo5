package br.ufg.inf.canteiro.orm.modelo;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.orm.persister.LocalDatePersister;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.LocalDate;

/**
 * Alocação (tabela {@code alocacao}): entidade associativa da relação <b>N:M</b> Funcionário–Obra.
 *
 * <p>O ORMLite não tem {@code @ManyToMany}; a tabela associativa é uma classe explícita com duas chaves
 * estrangeiras e atributos próprios (função na obra e período).</p>
 */
@DatabaseTable(tableName = Alocacao.TABELA)
public class Alocacao extends EntidadeBase {

    /** Nome da tabela. */
    public static final String TABELA = "alocacao";
    /** Coluna da chave estrangeira para o funcionário. */
    public static final String COLUNA_FUNCIONARIO = "funcionario_id";
    /** Coluna da chave estrangeira para a obra. */
    public static final String COLUNA_OBRA = "obra_id";
    /** Coluna do início da alocação. */
    public static final String COLUNA_DATA_INICIO = "data_inicio";
    /** Coluna do fim da alocação ({@code NULL} = em aberto). */
    public static final String COLUNA_DATA_FIM = "data_fim";

    @DatabaseField(foreign = true, columnName = COLUNA_FUNCIONARIO, canBeNull = false, index = true,
            columnDefinition = "VARCHAR REFERENCES funcionario(id)")
    private Funcionario funcionario;

    @DatabaseField(foreign = true, columnName = COLUNA_OBRA, canBeNull = false, index = true,
            columnDefinition = "VARCHAR REFERENCES obra(id)")
    private Obra obra;

    @DatabaseField(columnName = "funcao_na_obra", canBeNull = false, dataType = DataType.ENUM_STRING)
    private Funcao funcaoNaObra;

    @DatabaseField(columnName = COLUNA_DATA_INICIO, canBeNull = false, persisterClass = LocalDatePersister.class)
    private LocalDate dataInicio;

    @DatabaseField(columnName = COLUNA_DATA_FIM, persisterClass = LocalDatePersister.class)
    private LocalDate dataFim;

    /** Construtor vazio exigido pelo ORMLite. */
    public Alocacao() {
    }

    /**
     * Devolve o funcionário alocado (só o id preenchido, sem auto-refresh).
     *
     * @return funcionário referenciado
     */
    public Funcionario getFuncionario() {
        return funcionario;
    }

    /**
     * Define o funcionário alocado.
     *
     * @param funcionario funcionário referenciado
     */
    public void setFuncionario(Funcionario funcionario) {
        this.funcionario = funcionario;
    }

    /**
     * Devolve o id do funcionário.
     *
     * @return id do funcionário, ou {@code null}
     */
    public String getFuncionarioId() {
        return idDe(funcionario);
    }

    /**
     * Devolve a obra (só o id preenchido, sem auto-refresh).
     *
     * @return obra referenciada
     */
    public Obra getObra() {
        return obra;
    }

    /**
     * Define a obra.
     *
     * @param obra obra referenciada
     */
    public void setObra(Obra obra) {
        this.obra = obra;
    }

    /**
     * Devolve o id da obra.
     *
     * @return id da obra, ou {@code null}
     */
    public String getObraId() {
        return idDe(obra);
    }

    /**
     * Devolve a função exercida nesta obra.
     *
     * @return função na obra
     */
    public Funcao getFuncaoNaObra() {
        return funcaoNaObra;
    }

    /**
     * Define a função exercida nesta obra.
     *
     * @param funcaoNaObra função na obra (pode diferir da cadastral)
     */
    public void setFuncaoNaObra(Funcao funcaoNaObra) {
        this.funcaoNaObra = funcaoNaObra;
    }

    /**
     * Devolve o início da alocação.
     *
     * @return data de início
     */
    public LocalDate getDataInicio() {
        return dataInicio;
    }

    /**
     * Define o início da alocação.
     *
     * @param dataInicio data de início
     */
    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }

    /**
     * Devolve o fim da alocação.
     *
     * @return data de fim, ou {@code null} se em aberto
     */
    public LocalDate getDataFim() {
        return dataFim;
    }

    /**
     * Define o fim da alocação.
     *
     * @param dataFim data de fim ({@code null} = em aberto)
     */
    public void setDataFim(LocalDate dataFim) {
        this.dataFim = dataFim;
    }
}
