package br.ufg.inf.canteiro.api.repositorio;

import br.ufg.inf.canteiro.api.documento.ConsumoDocumento;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Acesso à coleção {@code consumos} (relação N:M material–etapa).
 */
public interface ConsumoRepositorio extends MongoRepository<ConsumoDocumento, String> {

    /**
     * Busca um consumo não excluído.
     *
     * @param id identificador
     * @return o consumo, se existir e não estiver excluído
     */
    Optional<ConsumoDocumento> findByIdAndExcluidoFalse(String id);

    /**
     * Lista os consumos não excluídos de uma etapa, dos mais recentes para os mais antigos.
     *
     * @param etapaId etapa
     * @return consumos ativos
     */
    List<ConsumoDocumento> findByEtapaIdAndExcluidoFalseOrderByDataDesc(String etapaId);

    /**
     * Lista os consumos não excluídos de várias etapas (usado no resumo da obra).
     *
     * @param etapaIds etapas
     * @return consumos ativos
     */
    List<ConsumoDocumento> findByEtapaIdInAndExcluidoFalse(Collection<String> etapaIds);

    /**
     * Indica se o material tem algum consumo não excluído.
     *
     * @param materialId material
     * @return {@code true} se houver consumo ativo
     */
    boolean existsByMaterialIdAndExcluidoFalse(String materialId);
}
