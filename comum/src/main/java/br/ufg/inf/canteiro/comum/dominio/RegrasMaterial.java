package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.erro.ColetorErros;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Regras da entidade Material.
 */
public final class RegrasMaterial {

    private RegrasMaterial() {
    }

    /**
     * Valida os campos do material, acumulando todos os erros.
     *
     * @param material material a validar
     * @throws ValidacaoException se algum campo for inválido
     */
    public static void validar(MaterialDTO material) {
        ColetorErros erros = new ColetorErros();
        RegrasComuns.idOpcional(erros, material.id());
        erros.texto("nome", material.nome(), 2, 100);
        erros.obrigatorio("unidade", material.unidade());
        erros.decimal("custoUnitario", material.custoUnitario(), 2, false);
        erros.lancarSeHouverErros();
    }

    /**
     * Monta a chave de unicidade do material: nome sem espaços nas pontas, espaços internos colapsados e em
     * minúsculas, mais a unidade.
     *
     * @param nome    nome do material
     * @param unidade unidade de medida
     * @return chave (ex.: {@code "cimento cp-ii|SACO"})
     */
    public static String chaveUnicidade(String nome, Unidade unidade) {
        String normalizado = nome == null ? "" : nome.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        return normalizado + "|" + unidade;
    }

    /**
     * Exige que nenhum outro material ativo tenha o mesmo nome normalizado e a mesma unidade.
     *
     * @param material   material sendo gravado
     * @param existentes materiais cadastrados (os excluídos são ignorados)
     * @throws RegraDeNegocioException se houver duplicidade
     */
    public static void validarUnicidade(MaterialDTO material, List<MaterialDTO> existentes) {
        String chave = chaveUnicidade(material.nome(), material.unidade());
        boolean duplicado = existentes.stream()
                .filter(m -> !m.excluido())
                .filter(m -> !Objects.equals(m.id(), material.id()))
                .anyMatch(m -> chaveUnicidade(m.nome(), m.unidade()).equals(chave));
        if (duplicado) {
            throw new RegraDeNegocioException("Já existe o material \"" + material.nome() + "\" com a unidade "
                    + material.unidade().simbolo() + ".");
        }
    }
}
