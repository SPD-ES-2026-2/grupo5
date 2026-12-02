package br.ufg.inf.canteiro.api.documento;

import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Alvará embutido como subdocumento {@code obras.alvara} (relação 1:1 com a obra).
 *
 * <p>Carrega os mesmos campos comuns do domínio ({@code id}, {@code criadoEm}, {@code atualizadoEm},
 * {@code excluido}). O {@code id} é gravado com o nome {@code id} (e não {@code _id}): o {@code @Field} explícito
 * impede o Spring Data de tratá-lo como identificador do subdocumento. A exclusão é lógica: o subdocumento
 * permanece com {@code excluido = true}. O {@code obraId} do DTO é o {@code _id} do documento pai.</p>
 */
public class AlvaraEmbutido {

    @Field("id")
    private String id;
    private Instant criadoEm;
    private Instant atualizadoEm;
    private boolean excluido;
    private String numero;
    private String orgaoEmissor;
    private LocalDate dataEmissao;
    private LocalDate dataValidade;

    /**
     * Construtor vazio exigido pelo Spring Data.
     */
    public AlvaraEmbutido() {
        // sem estado inicial
    }

    /**
     * Devolve o identificador (UUID) do alvará.
     *
     * @return identificador
     */
    public String getId() {
        return id;
    }

    /**
     * Define o identificador (UUID) do alvará.
     *
     * @param id identificador
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Devolve o instante de criação.
     *
     * @return instante de criação (UTC)
     */
    public Instant getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define o instante de criação.
     *
     * @param criadoEm instante de criação (UTC)
     */
    public void setCriadoEm(Instant criadoEm) {
        this.criadoEm = criadoEm;
    }

    /**
     * Devolve o instante da última escrita.
     *
     * @return instante da última escrita (UTC)
     */
    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    /**
     * Define o instante da última escrita.
     *
     * @param atualizadoEm instante da última escrita (UTC)
     */
    public void setAtualizadoEm(Instant atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    /**
     * Indica exclusão lógica.
     *
     * @return {@code true} se excluído
     */
    public boolean isExcluido() {
        return excluido;
    }

    /**
     * Marca ou desmarca a exclusão lógica.
     *
     * @param excluido {@code true} para excluir logicamente
     */
    public void setExcluido(boolean excluido) {
        this.excluido = excluido;
    }

    /**
     * Devolve o número do alvará.
     *
     * @return número
     */
    public String getNumero() {
        return numero;
    }

    /**
     * Define o número do alvará.
     *
     * @param numero número
     */
    public void setNumero(String numero) {
        this.numero = numero;
    }

    /**
     * Devolve o órgão emissor.
     *
     * @return órgão emissor
     */
    public String getOrgaoEmissor() {
        return orgaoEmissor;
    }

    /**
     * Define o órgão emissor.
     *
     * @param orgaoEmissor órgão emissor
     */
    public void setOrgaoEmissor(String orgaoEmissor) {
        this.orgaoEmissor = orgaoEmissor;
    }

    /**
     * Devolve a data de emissão.
     *
     * @return data de emissão
     */
    public LocalDate getDataEmissao() {
        return dataEmissao;
    }

    /**
     * Define a data de emissão.
     *
     * @param dataEmissao data de emissão
     */
    public void setDataEmissao(LocalDate dataEmissao) {
        this.dataEmissao = dataEmissao;
    }

    /**
     * Devolve a data de validade.
     *
     * @return data de validade
     */
    public LocalDate getDataValidade() {
        return dataValidade;
    }

    /**
     * Define a data de validade.
     *
     * @param dataValidade data de validade
     */
    public void setDataValidade(LocalDate dataValidade) {
        this.dataValidade = dataValidade;
    }
}
