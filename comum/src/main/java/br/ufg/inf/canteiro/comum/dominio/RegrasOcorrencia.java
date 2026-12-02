package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.erro.ColetorErros;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;

import java.time.Duration;
import java.time.Instant;

/**
 * Regras da entidade Ocorrência.
 */
public final class RegrasOcorrencia {

    /** Tolerância para relógios ligeiramente adiantados ao validar "data não futura". */
    public static final Duration TOLERANCIA_FUTURO = Duration.ofMinutes(5);

    private RegrasOcorrencia() {
    }

    /**
     * Valida os campos da ocorrência, acumulando todos os erros. Um acidente exige gravidade média ou alta.
     *
     * @param ocorrencia ocorrência a validar
     * @param agora      instante de referência para "não futura"
     * @throws ValidacaoException se algum campo for inválido
     */
    public static void validar(OcorrenciaDTO ocorrencia, Instant agora) {
        ColetorErros erros = new ColetorErros();
        RegrasComuns.idOpcional(erros, ocorrencia.id());
        RegrasComuns.referencia(erros, "etapaId", ocorrencia.etapaId());
        if (erros.obrigatorio("dataHora", ocorrencia.dataHora())) {
            erros.se(ocorrencia.dataHora().isAfter(agora.plus(TOLERANCIA_FUTURO)), "dataHora",
                    "não pode estar no futuro");
        }
        erros.obrigatorio("tipo", ocorrencia.tipo());
        if (erros.obrigatorio("gravidade", ocorrencia.gravidade())) {
            erros.se(ocorrencia.tipo() == TipoOcorrencia.ACIDENTE && ocorrencia.gravidade() == Gravidade.BAIXA,
                    "gravidade", "um acidente deve ter gravidade média ou alta");
        }
        erros.texto("descricao", ocorrencia.descricao(), 5, 1000);
        erros.se(ocorrencia.impactoDias() < 0, "impactoDias", "não pode ser negativo");
        erros.lancarSeHouverErros();
    }
}
