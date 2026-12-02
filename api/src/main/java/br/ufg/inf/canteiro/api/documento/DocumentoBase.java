package br.ufg.inf.canteiro.api.documento;

import org.springframework.data.annotation.Id;

import java.time.Instant;

/**
 * Campos comuns a todo documento sincronizável: {@code _id} (UUID do domínio), carimbos de tempo em UTC e
 * exclusão lógica.
 */
public abstract class DocumentoBase {

    @Id
    private String id;
    private Instant criadoEm;
    private Instant atualizadoEm;
    private boolean excluido;

    /**
     * Construtor para as subclasses (o Spring Data usa o construtor vazio).
     */
    protected DocumentoBase() {
        // sem estado inicial
    }

    /**
     * Devolve o identificador (UUID), gravado como {@code _id}.
     *
     * @return identificador
     */
    public String getId() {
        return id;
    }

    /**
     * Define o identificador (UUID).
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
     * Marca o documento como excluído logicamente, atualizando o carimbo de tempo.
     *
     * @param agora instante da exclusão
     */
    public void marcarExcluido(Instant agora) {
        this.excluido = true;
        this.atualizadoEm = agora;
    }
}
