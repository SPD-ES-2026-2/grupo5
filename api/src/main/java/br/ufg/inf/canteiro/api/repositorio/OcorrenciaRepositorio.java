package br.ufg.inf.canteiro.api.repositorio;

import br.ufg.inf.canteiro.api.documento.OcorrenciaDocumento;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Acesso à coleção {@code ocorrencias}.
 */
public interface OcorrenciaRepositorio extends MongoRepository<OcorrenciaDocumento, String> {

    /**
     * Busca uma ocorrência não excluída.
     *
     * @param id identificador
     * @return a ocorrência, se existir e não estiver excluída
     */
    Optional<OcorrenciaDocumento> findByIdAndExcluidoFalse(String id);

    /**
     * Lista as ocorrências não excluídas de uma etapa, das mais recentes para as mais antigas.
     *
     * @param etapaId etapa
     * @return ocorrências ativas
     */
    List<OcorrenciaDocumento> findByEtapaIdAndExcluidoFalseOrderByDataHoraDesc(String etapaId);

    /**
     * Lista as ocorrências não excluídas de várias etapas (usado no resumo da obra).
     *
     * @param etapaIds etapas
     * @return ocorrências ativas
     */
    List<OcorrenciaDocumento> findByEtapaIdInAndExcluidoFalse(Collection<String> etapaIds);
}
