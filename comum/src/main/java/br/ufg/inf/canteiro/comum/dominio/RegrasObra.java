package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.ColetorErros;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Regras da entidade Obra: campos, transições de status e conclusão.
 */
public final class RegrasObra {

    private static final Map<StatusObra, Set<StatusObra>> TRANSICOES = Map.of(
            StatusObra.PLANEJADA, Set.of(StatusObra.EM_ANDAMENTO),
            StatusObra.EM_ANDAMENTO, Set.of(StatusObra.PARALISADA, StatusObra.CONCLUIDA),
            StatusObra.PARALISADA, Set.of(StatusObra.EM_ANDAMENTO),
            StatusObra.CONCLUIDA, Set.of());

    private RegrasObra() {
    }

    /**
     * Valida os campos da obra, acumulando todos os erros.
     *
     * @param obra obra a validar
     * @throws ValidacaoException se algum campo for inválido
     */
    public static void validar(ObraDTO obra) {
        ColetorErros erros = new ColetorErros();
        RegrasComuns.idOpcional(erros, obra.id());
        erros.texto("nome", obra.nome(), 3, 120);
        erros.texto("endereco", obra.endereco(), 1, 200);
        erros.texto("cidade", obra.cidade(), 1, 80);
        if (erros.obrigatorio("uf", obra.uf())) {
            erros.se(!Uf.valida(obra.uf()), "uf", "deve ser a sigla de uma UF (ex.: GO)");
        }
        erros.textoOpcional("responsavelTecnico", obra.responsavelTecnico(), 1, 120);
        boolean temInicio = erros.obrigatorio("dataInicio", obra.dataInicio());
        boolean temFim = erros.obrigatorio("dataPrevistaFim", obra.dataPrevistaFim());
        if (temInicio && temFim) {
            erros.se(obra.dataPrevistaFim().isBefore(obra.dataInicio()), "dataPrevistaFim",
                    "não pode ser anterior à data de início");
        }
        erros.obrigatorio("status", obra.status());
        erros.lancarSeHouverErros();
    }

    /**
     * Indica se a obra pode passar de um status para outro. Manter o mesmo status é sempre permitido.
     *
     * @param de   status atual
     * @param para status desejado
     * @return {@code true} se a transição for permitida
     */
    public static boolean transicaoPermitida(StatusObra de, StatusObra para) {
        return de == para || TRANSICOES.get(de).contains(para);
    }

    /**
     * Exige que a transição de status seja permitida.
     *
     * @param de   status atual
     * @param para status desejado
     * @throws RegraDeNegocioException se a transição não for permitida
     */
    public static void validarTransicao(StatusObra de, StatusObra para) {
        if (!transicaoPermitida(de, para)) {
            throw new RegraDeNegocioException("Não é permitido mudar a obra de \"" + de.descricao()
                    + "\" para \"" + para.descricao() + "\".");
        }
    }

    /**
     * Indica se a obra pode ser concluída: todas as etapas não excluídas precisam estar concluídas.
     *
     * @param etapas etapas da obra (as excluídas são ignoradas)
     * @return {@code true} se nenhuma etapa ativa estiver pendente
     */
    public static boolean podeConcluir(List<EtapaDTO> etapas) {
        return etapas.stream()
                .filter(e -> !e.excluido())
                .allMatch(e -> RegrasEtapa.statusPara(e.percentualConcluido()) == StatusEtapa.CONCLUIDA);
    }

    /**
     * Valida uma mudança de status, incluindo a exigência de etapas concluídas para {@code CONCLUIDA}.
     *
     * @param de     status atual
     * @param para   status desejado
     * @param etapas etapas da obra
     * @throws RegraDeNegocioException se a transição não for permitida ou houver etapa pendente
     */
    public static void validarMudancaDeStatus(StatusObra de, StatusObra para, List<EtapaDTO> etapas) {
        validarTransicao(de, para);
        if (para == StatusObra.CONCLUIDA && de != StatusObra.CONCLUIDA && !podeConcluir(etapas)) {
            throw new RegraDeNegocioException(
                    "A obra só pode ser concluída quando todas as etapas estiverem concluídas.");
        }
    }
}
