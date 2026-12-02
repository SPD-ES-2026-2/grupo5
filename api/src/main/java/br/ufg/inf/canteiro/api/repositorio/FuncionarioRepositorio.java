package br.ufg.inf.canteiro.api.repositorio;

import br.ufg.inf.canteiro.api.documento.FuncionarioDocumento;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Acesso à coleção {@code funcionarios}.
 */
public interface FuncionarioRepositorio extends MongoRepository<FuncionarioDocumento, String> {

    /**
     * Busca um funcionário não excluído.
     *
     * @param id identificador
     * @return o funcionário, se existir e não estiver excluído
     */
    Optional<FuncionarioDocumento> findByIdAndExcluidoFalse(String id);

    /**
     * Lista os funcionários não excluídos, por nome.
     *
     * @return funcionários ativos no cadastro
     */
    List<FuncionarioDocumento> findByExcluidoFalseOrderByNomeAsc();

    /**
     * Lista os funcionários não excluídos filtrando pelo campo {@code ativo}.
     *
     * @param ativo valor do campo {@code ativo}
     * @return funcionários encontrados
     */
    List<FuncionarioDocumento> findByExcluidoFalseAndAtivoOrderByNomeAsc(boolean ativo);

    /**
     * Indica se outro funcionário não excluído já usa o CPF.
     *
     * @param cpf CPF sem máscara
     * @param id  funcionário a desconsiderar (o que está sendo gravado)
     * @return {@code true} se o CPF já estiver em uso
     */
    boolean existsByCpfAndExcluidoFalseAndIdNot(String cpf, String id);
}
