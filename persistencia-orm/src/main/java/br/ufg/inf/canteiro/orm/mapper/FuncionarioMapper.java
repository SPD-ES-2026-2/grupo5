package br.ufg.inf.canteiro.orm.mapper;

import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.orm.modelo.Funcionario;

/**
 * Converte {@link Funcionario} ↔ {@link FuncionarioDTO}.
 */
public final class FuncionarioMapper {

    private FuncionarioMapper() {
    }

    /**
     * Converte a entidade em DTO.
     *
     * @param e entidade
     * @return DTO com os mesmos valores
     */
    public static FuncionarioDTO paraDTO(Funcionario e) {
        return new FuncionarioDTO(e.getId(), e.getCriadoEm(), e.getAtualizadoEm(), e.isExcluido(), e.getNome(),
                e.getCpf(), e.getFuncao(), e.getTelefone(), e.isAtivo());
    }

    /**
     * Converte o DTO em entidade (nova instância, sem coleções carregadas).
     *
     * @param d DTO
     * @return entidade com os mesmos valores
     */
    public static Funcionario paraEntidade(FuncionarioDTO d) {
        Funcionario e = new Funcionario();
        e.setId(d.id());
        e.setCriadoEm(d.criadoEm());
        e.setAtualizadoEm(d.atualizadoEm());
        e.setExcluido(d.excluido());
        e.setNome(d.nome());
        e.setCpf(d.cpf());
        e.setFuncao(d.funcao());
        e.setTelefone(d.telefone());
        e.setAtivo(d.ativo());
        return e;
    }
}
