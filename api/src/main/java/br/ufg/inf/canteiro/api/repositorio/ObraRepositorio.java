package br.ufg.inf.canteiro.api.repositorio;

import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Acesso à coleção {@code obras} (inclui o alvará embutido).
 */
public interface ObraRepositorio extends MongoRepository<ObraDocumento, String> {

    /**
     * Busca uma obra não excluída.
     *
     * @param id identificador
     * @return a obra, se existir e não estiver excluída
     */
    Optional<ObraDocumento> findByIdAndExcluidoFalse(String id);

    /**
     * Lista as obras não excluídas, por nome.
     *
     * @return obras ativas
     */
    List<ObraDocumento> findByExcluidoFalseOrderByNomeAsc();

    /**
     * Lista as obras não excluídas com o status informado.
     *
     * @param status status desejado
     * @return obras ativas no status
     */
    List<ObraDocumento> findByExcluidoFalseAndStatusOrderByNomeAsc(StatusObra status);

    /**
     * Lista as obras não excluídas cujo nome contém o trecho (sem diferenciar maiúsculas).
     *
     * @param nome trecho do nome
     * @return obras ativas encontradas
     */
    List<ObraDocumento> findByExcluidoFalseAndNomeContainingIgnoreCaseOrderByNomeAsc(String nome);

    /**
     * Combina os filtros de status e de nome.
     *
     * @param status status desejado
     * @param nome   trecho do nome
     * @return obras ativas encontradas
     */
    List<ObraDocumento> findByExcluidoFalseAndStatusAndNomeContainingIgnoreCaseOrderByNomeAsc(StatusObra status,
                                                                                               String nome);

    /**
     * Indica se outra obra ativa já tem um alvará ativo com este número.
     *
     * @param numero número do alvará
     * @param obraId obra a desconsiderar (a dona do alvará sendo gravado)
     * @return {@code true} se o número já estiver em uso
     */
    boolean existsByAlvaraNumeroAndAlvaraExcluidoFalseAndIdNot(String numero, String obraId);
}
