package br.ufg.inf.canteiro.orm.sincronizacao;

import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.sincronizacao.Aplicador;
import br.ufg.inf.canteiro.comum.sincronizacao.FalhaAplicacaoException;
import br.ufg.inf.canteiro.comum.sincronizacao.ResultadoAplicacao;
import br.ufg.inf.canteiro.orm.Banco;
import br.ufg.inf.canteiro.orm.PersistenciaException;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;

import java.util.Objects;

/**
 * Aplica no SQLite do canteiro ({@code BD1}) os eventos que vêm do escritório ({@code BD2}).
 *
 * <p>Usa {@link Repositorios#aplicarRemoto(RegistroSincronizavel)}: grava sem validar regras de domínio, sem gerar
 * outbox (sem eco) e respeitando "última escrita vence" com empate a favor do escritório. Do lado relacional não há
 * transformação de formato: o alvará já é uma tabela própria e os valores decimais já chegam como
 * {@code BigDecimal} no DTO.</p>
 *
 * <p>Falhas do banco (chave estrangeira de um pai que ainda não chegou, índice único, arquivo ocupado) são
 * recuperáveis; um evento com dados ilegíveis é falha definitiva.</p>
 */
public class AplicadorSqlite implements Aplicador {

    private final Banco banco;
    private final Repositorios repositorios;
    private final boolean fecharBanco;

    /**
     * Cria o aplicador sobre um banco já aberto.
     *
     * @param banco       banco SQLite (o mesmo arquivo do desktop)
     * @param fecharBanco {@code true} se o aplicador é dono do banco e deve fechá-lo em {@link #close()}
     */
    public AplicadorSqlite(Banco banco, boolean fecharBanco) {
        this.banco = Objects.requireNonNull(banco, "banco");
        this.repositorios = new Repositorios(banco);
        this.fecharBanco = fecharBanco;
    }

    /**
     * Banco em que este aplicador grava.
     *
     * @return {@link Origem#BD1}
     */
    @Override
    public Origem banco() {
        return Origem.BD1;
    }

    /**
     * Aplica o registro do evento no SQLite.
     *
     * @param evento evento com origem {@code BD2}
     * @return {@link ResultadoAplicacao#APLICADO} ou {@link ResultadoAplicacao#DESCARTADO_LWW}
     * @throws FalhaAplicacaoException se o evento não for do escritório, se os dados forem ilegíveis
     *                                 (definitiva) ou se o banco recusar a gravação (recuperável)
     */
    @Override
    public ResultadoAplicacao aplicar(EventoSincronizacao evento) {
        Objects.requireNonNull(evento, "evento");
        if (evento.source() != Origem.BD2) {
            throw FalhaAplicacaoException.definitiva("O SQLite só recebe eventos do escritório (BD2), não de "
                    + evento.source(), null);
        }
        RegistroSincronizavel dto;
        try {
            dto = evento.dados();
        } catch (RuntimeException e) {
            throw FalhaAplicacaoException.definitiva("Dados ilegíveis no evento " + evento.eventId() + ": "
                    + e.getMessage(), e);
        }
        if (dto.id() == null || dto.atualizadoEm() == null) {
            throw FalhaAplicacaoException.definitiva("Evento " + evento.eventId() + " sem id ou atualizadoEm", null);
        }
        try {
            return repositorios.aplicarRemoto(dto) ? ResultadoAplicacao.APLICADO : ResultadoAplicacao.DESCARTADO_LWW;
        } catch (PersistenciaException e) {
            throw FalhaAplicacaoException.recuperavel("SQLite recusou " + evento.entity() + " " + dto.id() + ": "
                    + causaRaiz(e), e);
        }
    }

    /**
     * Repositórios usados pelo aplicador (para consulta em testes e no provedor).
     *
     * @return repositórios
     */
    public Repositorios repositorios() {
        return repositorios;
    }

    /**
     * Fecha o banco, se o aplicador for o dono dele.
     */
    @Override
    public void close() {
        if (fecharBanco) {
            banco.close();
        }
    }

    private static String causaRaiz(Throwable e) {
        Throwable atual = e;
        while (atual.getCause() != null && atual.getCause() != atual) {
            atual = atual.getCause();
        }
        return atual.getMessage();
    }
}
