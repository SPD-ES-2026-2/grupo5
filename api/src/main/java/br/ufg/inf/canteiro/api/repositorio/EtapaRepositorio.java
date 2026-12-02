package br.ufg.inf.canteiro.api.repositorio;

import br.ufg.inf.canteiro.api.documento.EtapaDocumento;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Acesso à coleção {@code etapas}.
 */
public interface EtapaRepositorio extends MongoRepository<EtapaDocumento, String> {

    /**
     * Busca uma etapa não excluída.
     *
     * @param id identificador
     * @return a etapa, se existir e não estiver excluída
     */
    Optional<EtapaDocumento> findByIdAndExcluidoFalse(String id);

    /**
     * Lista as etapas não excluídas de uma obra, pela ordem.
     *
     * @param obraId obra
     * @return etapas ativas da obra
     */
    List<EtapaDocumento> findByObraIdAndExcluidoFalseOrderByOrdemAsc(String obraId);
}
