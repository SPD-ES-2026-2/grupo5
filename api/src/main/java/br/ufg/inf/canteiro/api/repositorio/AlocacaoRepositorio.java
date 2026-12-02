package br.ufg.inf.canteiro.api.repositorio;

import br.ufg.inf.canteiro.api.documento.AlocacaoDocumento;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Acesso à coleção {@code alocacoes} (relação N:M funcionário–obra, navegável pelos dois lados).
 */
public interface AlocacaoRepositorio extends MongoRepository<AlocacaoDocumento, String> {

    /**
     * Busca uma alocação não excluída.
     *
     * @param id identificador
     * @return a alocação, se existir e não estiver excluída
     */
    Optional<AlocacaoDocumento> findByIdAndExcluidoFalse(String id);

    /**
     * Lista a equipe (alocações não excluídas) de uma obra.
     *
     * @param obraId obra
     * @return alocações ativas da obra
     */
    List<AlocacaoDocumento> findByObraIdAndExcluidoFalseOrderByDataInicioAsc(String obraId);

    /**
     * Lista as alocações não excluídas de um funcionário (as obras em que trabalha).
     *
     * @param funcionarioId funcionário
     * @return alocações ativas do funcionário
     */
    List<AlocacaoDocumento> findByFuncionarioIdAndExcluidoFalseOrderByDataInicioAsc(String funcionarioId);

    /**
     * Lista as alocações não excluídas de um funcionário numa obra (para checar sobreposição).
     *
     * @param funcionarioId funcionário
     * @param obraId        obra
     * @return alocações ativas do par
     */
    List<AlocacaoDocumento> findByFuncionarioIdAndObraIdAndExcluidoFalse(String funcionarioId, String obraId);

    /**
     * Indica se o funcionário tem alguma alocação não excluída.
     *
     * @param funcionarioId funcionário
     * @return {@code true} se houver alocação ativa
     */
    boolean existsByFuncionarioIdAndExcluidoFalse(String funcionarioId);
}
