package br.ufg.inf.canteiro.api.repositorio;

import br.ufg.inf.canteiro.api.documento.MaterialDocumento;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Acesso à coleção {@code materiais}.
 */
public interface MaterialRepositorio extends MongoRepository<MaterialDocumento, String> {

    /**
     * Busca um material não excluído.
     *
     * @param id identificador
     * @return o material, se existir e não estiver excluído
     */
    Optional<MaterialDocumento> findByIdAndExcluidoFalse(String id);

    /**
     * Lista os materiais não excluídos, por nome.
     *
     * @return materiais ativos
     */
    List<MaterialDocumento> findByExcluidoFalseOrderByNomeAsc();
}
