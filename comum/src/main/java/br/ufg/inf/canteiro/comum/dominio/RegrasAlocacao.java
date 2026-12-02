package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.ColetorErros;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Regras da entidade associativa Alocação (Funcionário N:M Obra).
 */
public final class RegrasAlocacao {

    private RegrasAlocacao() {
    }

    /**
     * Valida os campos da alocação, acumulando todos os erros.
     *
     * @param alocacao alocação a validar
     * @throws ValidacaoException se algum campo for inválido
     */
    public static void validar(AlocacaoDTO alocacao) {
        ColetorErros erros = new ColetorErros();
        RegrasComuns.idOpcional(erros, alocacao.id());
        RegrasComuns.referencia(erros, "funcionarioId", alocacao.funcionarioId());
        RegrasComuns.referencia(erros, "obraId", alocacao.obraId());
        erros.obrigatorio("funcaoNaObra", alocacao.funcaoNaObra());
        if (erros.obrigatorio("dataInicio", alocacao.dataInicio()) && alocacao.dataFim() != null) {
            erros.se(alocacao.dataFim().isBefore(alocacao.dataInicio()), "dataFim",
                    "não pode ser anterior à data de início");
        }
        erros.lancarSeHouverErros();
    }

    /**
     * Exige que o funcionário esteja ativo e que a obra não esteja concluída.
     *
     * @param funcionario funcionário a alocar
     * @param obra        obra de destino
     * @throws RegraDeNegocioException se alguma condição não for atendida
     */
    public static void validarVinculos(FuncionarioDTO funcionario, ObraDTO obra) {
        if (!funcionario.ativo()) {
            throw new RegraDeNegocioException("O funcionário " + funcionario.nome()
                    + " está inativo e não pode ser alocado.");
        }
        if (obra.status() == StatusObra.CONCLUIDA) {
            throw new RegraDeNegocioException("A obra " + obra.nome() + " está concluída e não aceita alocações.");
        }
    }

    /**
     * Indica se a nova alocação sobrepõe outra alocação ativa do mesmo funcionário na mesma obra.
     * Datas são inclusivas e {@code dataFim = null} é tratado como infinito; períodos adjacentes
     * (um termina no dia anterior ao início do outro) não se sobrepõem.
     *
     * @param nova       alocação sendo gravada
     * @param existentes alocações já cadastradas (de qualquer funcionário/obra; as não relacionadas são ignoradas)
     * @return {@code true} se houver sobreposição
     */
    public static boolean haSobreposicao(AlocacaoDTO nova, List<AlocacaoDTO> existentes) {
        return existentes.stream()
                .filter(a -> !a.excluido())
                .filter(a -> !Objects.equals(a.id(), nova.id()))
                .filter(a -> Objects.equals(a.funcionarioId(), nova.funcionarioId()))
                .filter(a -> Objects.equals(a.obraId(), nova.obraId()))
                .anyMatch(a -> periodosSeSobrepoem(nova.dataInicio(), nova.dataFim(), a.dataInicio(), a.dataFim()));
    }

    /**
     * Exige que a nova alocação não sobreponha outra do mesmo funcionário na mesma obra.
     *
     * @param nova       alocação sendo gravada
     * @param existentes alocações já cadastradas
     * @throws RegraDeNegocioException se houver sobreposição
     */
    public static void validarSobreposicao(AlocacaoDTO nova, List<AlocacaoDTO> existentes) {
        if (haSobreposicao(nova, existentes)) {
            throw new RegraDeNegocioException(
                    "O funcionário já tem uma alocação nesta obra que se sobrepõe a este período.");
        }
    }

    /**
     * Indica se a alocação está vigente na data (ativa, já iniciada e não encerrada).
     *
     * @param alocacao alocação
     * @param data     data de referência
     * @return {@code true} se vigente
     */
    public static boolean vigenteEm(AlocacaoDTO alocacao, LocalDate data) {
        return !alocacao.excluido()
                && !alocacao.dataInicio().isAfter(data)
                && (alocacao.dataFim() == null || !alocacao.dataFim().isBefore(data));
    }

    private static boolean periodosSeSobrepoem(LocalDate inicioA, LocalDate fimA, LocalDate inicioB, LocalDate fimB) {
        LocalDate fimEfetivoA = fimA == null ? LocalDate.MAX : fimA;
        LocalDate fimEfetivoB = fimB == null ? LocalDate.MAX : fimB;
        return !inicioA.isAfter(fimEfetivoB) && !inicioB.isAfter(fimEfetivoA);
    }
}
