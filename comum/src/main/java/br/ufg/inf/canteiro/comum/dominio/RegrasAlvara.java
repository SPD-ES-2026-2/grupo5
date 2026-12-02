package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.erro.ColetorErros;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Regras da entidade Alvará: campos e situação na data.
 */
public final class RegrasAlvara {

    /** Antecedência, em dias, a partir da qual o alvará passa a "a vencer". */
    public static final int DIAS_AVISO_VENCIMENTO = 30;

    private RegrasAlvara() {
    }

    /**
     * Valida os campos do alvará, acumulando todos os erros.
     *
     * @param alvara alvará a validar
     * @throws ValidacaoException se algum campo for inválido
     */
    public static void validar(AlvaraDTO alvara) {
        ColetorErros erros = new ColetorErros();
        RegrasComuns.idOpcional(erros, alvara.id());
        RegrasComuns.referencia(erros, "obraId", alvara.obraId());
        erros.texto("numero", alvara.numero(), 1, 40);
        erros.texto("orgaoEmissor", alvara.orgaoEmissor(), 1, 120);
        boolean temEmissao = erros.obrigatorio("dataEmissao", alvara.dataEmissao());
        boolean temValidade = erros.obrigatorio("dataValidade", alvara.dataValidade());
        if (temEmissao && temValidade) {
            erros.se(!alvara.dataValidade().isAfter(alvara.dataEmissao()), "dataValidade",
                    "deve ser posterior à data de emissão");
        }
        erros.lancarSeHouverErros();
    }

    /**
     * Calcula a situação do alvará na data: vencido se a validade já passou; a vencer se faltam
     * {@value #DIAS_AVISO_VENCIMENTO} dias ou menos (inclusive o próprio dia do vencimento); vigente caso contrário.
     * Alvará nulo ou excluído resulta em {@link SituacaoAlvara#SEM_ALVARA}.
     *
     * @param alvara alvará da obra (pode ser nulo)
     * @param hoje   data de referência
     * @return situação do alvará
     */
    public static SituacaoAlvara situacao(AlvaraDTO alvara, LocalDate hoje) {
        if (alvara == null || alvara.excluido()) {
            return SituacaoAlvara.SEM_ALVARA;
        }
        if (hoje.isAfter(alvara.dataValidade())) {
            return SituacaoAlvara.VENCIDO;
        }
        long diasRestantes = ChronoUnit.DAYS.between(hoje, alvara.dataValidade());
        return diasRestantes <= DIAS_AVISO_VENCIMENTO ? SituacaoAlvara.A_VENCER : SituacaoAlvara.VIGENTE;
    }
}
