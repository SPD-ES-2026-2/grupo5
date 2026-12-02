package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.ColetorErros;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;

import java.util.List;
import java.util.Objects;

/**
 * Regras da entidade Etapa: campos, datas dentro da obra, status derivado e ordem única.
 */
public final class RegrasEtapa {

    private RegrasEtapa() {
    }

    /**
     * Valida os campos da etapa e o intervalo de datas em relação à obra, acumulando todos os erros.
     *
     * @param etapa etapa a validar
     * @param obra  obra a que a etapa pertence
     * @throws ValidacaoException se algum campo for inválido
     */
    public static void validar(EtapaDTO etapa, ObraDTO obra) {
        ColetorErros erros = new ColetorErros();
        RegrasComuns.idOpcional(erros, etapa.id());
        RegrasComuns.referencia(erros, "obraId", etapa.obraId());
        erros.texto("nome", etapa.nome(), 3, 100);
        erros.se(etapa.ordem() < 1, "ordem", "deve ser maior ou igual a 1");
        erros.se(etapa.percentualConcluido() < 0 || etapa.percentualConcluido() > 100,
                "percentualConcluido", "deve estar entre 0 e 100");
        boolean temInicio = erros.obrigatorio("dataInicioPrevista", etapa.dataInicioPrevista());
        boolean temFim = erros.obrigatorio("dataFimPrevista", etapa.dataFimPrevista());
        if (temInicio && obra != null && obra.dataInicio() != null && obra.dataPrevistaFim() != null) {
            erros.se(etapa.dataInicioPrevista().isBefore(obra.dataInicio())
                            || etapa.dataInicioPrevista().isAfter(obra.dataPrevistaFim()),
                    "dataInicioPrevista", "deve estar dentro do período da obra");
        }
        if (temInicio && temFim) {
            erros.se(etapa.dataFimPrevista().isBefore(etapa.dataInicioPrevista()), "dataFimPrevista",
                    "não pode ser anterior ao início previsto");
        }
        if (temFim && obra != null && obra.dataPrevistaFim() != null) {
            erros.se(etapa.dataFimPrevista().isAfter(obra.dataPrevistaFim()), "dataFimPrevista",
                    "não pode passar da data prevista de fim da obra");
        }
        if (obra != null && etapa.obraId() != null && obra.id() != null) {
            erros.se(!etapa.obraId().equals(obra.id()), "obraId", "não corresponde à obra informada");
        }
        erros.lancarSeHouverErros();
    }

    /**
     * Deriva o status do percentual concluído: 0 → não iniciada; 1–99 → em andamento; 100 → concluída.
     *
     * @param percentual percentual concluído (0–100)
     * @return status correspondente
     * @throws IllegalArgumentException se o percentual estiver fora de 0–100
     */
    public static StatusEtapa statusPara(int percentual) {
        if (percentual < 0 || percentual > 100) {
            throw new IllegalArgumentException("Percentual fora de 0–100: " + percentual);
        }
        if (percentual == 0) {
            return StatusEtapa.NAO_INICIADA;
        }
        return percentual == 100 ? StatusEtapa.CONCLUIDA : StatusEtapa.EM_ANDAMENTO;
    }

    /**
     * Indica se a ordem está livre entre as etapas ativas da obra, desconsiderando a própria etapa.
     *
     * @param ordem          ordem desejada
     * @param etapaId        id da etapa sendo gravada ({@code null} numa criação)
     * @param etapasDaObra   etapas da mesma obra (as excluídas são ignoradas)
     * @return {@code true} se nenhuma outra etapa ativa usa a ordem
     */
    public static boolean ordemDisponivel(int ordem, String etapaId, List<EtapaDTO> etapasDaObra) {
        return etapasDaObra.stream()
                .filter(e -> !e.excluido())
                .filter(e -> !Objects.equals(e.id(), etapaId))
                .noneMatch(e -> e.ordem() == ordem);
    }

    /**
     * Exige que a ordem esteja livre entre as etapas ativas da obra.
     *
     * @param etapa        etapa sendo gravada
     * @param etapasDaObra etapas da mesma obra
     * @throws RegraDeNegocioException se outra etapa ativa já usa a ordem
     */
    public static void validarOrdem(EtapaDTO etapa, List<EtapaDTO> etapasDaObra) {
        if (!ordemDisponivel(etapa.ordem(), etapa.id(), etapasDaObra)) {
            throw new RegraDeNegocioException("Já existe uma etapa com a ordem " + etapa.ordem() + " nesta obra.");
        }
    }
}
