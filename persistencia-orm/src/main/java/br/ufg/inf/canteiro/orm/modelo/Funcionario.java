package br.ufg.inf.canteiro.orm.modelo;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import com.j256.ormlite.dao.ForeignCollection;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.field.ForeignCollectionField;
import com.j256.ormlite.table.DatabaseTable;

/**
 * Funcionário (tabela {@code funcionario}). Participa da relação N:M Funcionário–Obra pela associativa
 * {@link Alocacao}, navegável por {@link #getAlocacoes()}.
 *
 * <p>O CPF é único entre os não excluídos (índice único parcial {@code ux_funcionario_cpf}).</p>
 */
@DatabaseTable(tableName = Funcionario.TABELA)
public class Funcionario extends EntidadeBase {

    /** Nome da tabela. */
    public static final String TABELA = "funcionario";
    /** Coluna do nome. */
    public static final String COLUNA_NOME = "nome";
    /** Coluna do CPF (11 dígitos, sem máscara). */
    public static final String COLUNA_CPF = "cpf";
    /** Coluna do indicador de ativo. */
    public static final String COLUNA_ATIVO = "ativo";

    @DatabaseField(columnName = COLUNA_NOME, canBeNull = false)
    private String nome;

    @DatabaseField(columnName = COLUNA_CPF, canBeNull = false)
    private String cpf;

    @DatabaseField(columnName = "funcao", canBeNull = false, dataType = DataType.ENUM_STRING)
    private Funcao funcao;

    @DatabaseField(columnName = "telefone")
    private String telefone;

    @DatabaseField(columnName = COLUNA_ATIVO, canBeNull = false, defaultValue = "true")
    private boolean ativo = true;

    @ForeignCollectionField(eager = false, foreignFieldName = "funcionario")
    private ForeignCollection<Alocacao> alocacoes;

    /** Construtor vazio exigido pelo ORMLite. */
    public Funcionario() {
    }

    /**
     * Cria uma referência ao funcionário contendo só o id, para preencher chaves estrangeiras.
     *
     * @param id id do funcionário (pode ser nulo)
     * @return funcionário com apenas o id, ou {@code null} se o id for nulo
     */
    public static Funcionario referencia(String id) {
        if (id == null) {
            return null;
        }
        Funcionario funcionario = new Funcionario();
        funcionario.setId(id);
        return funcionario;
    }

    /**
     * Devolve o nome.
     *
     * @return nome
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define o nome.
     *
     * @param nome nome (3–120)
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Devolve o CPF (11 dígitos, sem máscara).
     *
     * @return CPF
     */
    public String getCpf() {
        return cpf;
    }

    /**
     * Define o CPF.
     *
     * @param cpf CPF com 11 dígitos, sem máscara
     */
    public void setCpf(String cpf) {
        this.cpf = cpf;
    }

    /**
     * Devolve a função cadastral.
     *
     * @return função
     */
    public Funcao getFuncao() {
        return funcao;
    }

    /**
     * Define a função cadastral.
     *
     * @param funcao função
     */
    public void setFuncao(Funcao funcao) {
        this.funcao = funcao;
    }

    /**
     * Devolve o telefone (10–11 dígitos, sem máscara).
     *
     * @return telefone, ou {@code null}
     */
    public String getTelefone() {
        return telefone;
    }

    /**
     * Define o telefone.
     *
     * @param telefone telefone sem máscara (opcional)
     */
    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    /**
     * Indica se o funcionário está ativo (só ativos podem ser alocados).
     *
     * @return {@code true} se ativo
     */
    public boolean isAtivo() {
        return ativo;
    }

    /**
     * Ativa ou inativa o funcionário.
     *
     * @param ativo {@code true} para ativo
     */
    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    /**
     * Devolve as alocações do funcionário (metade da relação N:M), carregadas sob demanda.
     *
     * @return coleção preguiçosa, ou {@code null} se a entidade não veio de um DAO
     */
    public ForeignCollection<Alocacao> getAlocacoes() {
        return alocacoes;
    }
}
