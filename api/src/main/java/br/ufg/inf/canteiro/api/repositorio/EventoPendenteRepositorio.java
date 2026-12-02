package br.ufg.inf.canteiro.api.repositorio;

import br.ufg.inf.canteiro.api.documento.EventoPendente;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * Acesso à coleção {@code outbox} (eventos de sincronização ainda não publicados).
 */
public interface EventoPendenteRepositorio extends MongoRepository<EventoPendente, String> {

    /**
     * Lista os 100 eventos pendentes mais antigos, na ordem em que falharam.
     *
     * @return eventos pendentes
     */
    List<EventoPendente> findTop100ByOrderByCriadoEmAsc();
}
