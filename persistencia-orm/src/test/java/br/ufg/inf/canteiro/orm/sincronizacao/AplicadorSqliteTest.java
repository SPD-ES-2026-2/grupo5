package br.ufg.inf.canteiro.orm.sincronizacao;

import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import br.ufg.inf.canteiro.comum.sincronizacao.FalhaAplicacaoException;
import br.ufg.inf.canteiro.comum.sincronizacao.ResultadoAplicacao;
import br.ufg.inf.canteiro.orm.Exemplos;
import br.ufg.inf.canteiro.orm.TesteComBanco;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static br.ufg.inf.canteiro.orm.Exemplos.AGORA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AplicadorSqliteTest extends TesteComBanco {

    private AplicadorSqlite aplicador() {
        return new AplicadorSqlite(banco, false);
    }

    private static EventoSincronizacao doEscritorio(TipoOperacao operacao,
                                                    br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel dto) {
        return EventoSincronizacao.criar(operacao, Origem.BD2, dto, AGORA);
    }

    private static ObraDTO obraRemota(String id, String nome, Instant atualizadoEm) {
        ObraDTO o = Exemplos.obra(nome);
        return new ObraDTO(id, AGORA, atualizadoEm, false, nome, o.endereco(), o.cidade(), o.uf(),
                o.responsavelTecnico(), o.dataInicio(), o.dataPrevistaFim(), o.status());
    }

    @Test
    @DisplayName("grava no SQLite o registro vindo do escritório, sem gerar outbox")
    void deveAplicarQuandoEventoDoEscritorio() {
        ObraDTO obra = obraRemota(Exemplos.id(), "Obra do escritório", AGORA);

        ResultadoAplicacao resultado = aplicador().aplicar(doEscritorio(TipoOperacao.CREATE, obra));

        assertThat(resultado).isEqualTo(ResultadoAplicacao.APLICADO);
        assertThat(repos.obras().buscarPorId(obra.id())).contains(obra);
        assertThat(repos.outbox().contar()).isZero();
        assertThat(aplicador().banco()).isEqualTo(Origem.BD1);
    }

    @Test
    @DisplayName("alvará vindo do escritório vai para a tabela própria")
    void deveGravarAlvaraNaTabelaQuandoEventoDeAlvara() {
        ObraDTO obra = novaObra();
        AlvaraDTO alvara = new AlvaraDTO(Exemplos.id(), AGORA, AGORA.plusSeconds(5), false, obra.id(), "ALV-9",
                "Prefeitura", Exemplos.HOJE, Exemplos.HOJE.plusYears(1));

        assertThat(aplicador().aplicar(doEscritorio(TipoOperacao.CREATE, alvara)))
                .isEqualTo(ResultadoAplicacao.APLICADO);

        assertThat(repos.alvaras().buscarPorId(alvara.id())).contains(alvara);
    }

    @Test
    @DisplayName("exclusão do escritório vira exclusão lógica no SQLite")
    void deveExcluirLogicamenteQuandoEventoDelete() {
        ObraDTO local = novaObra();
        ObraDTO excluida = new ObraDTO(local.id(), local.criadoEm(), local.atualizadoEm().plusSeconds(1), true,
                local.nome(), local.endereco(), local.cidade(), local.uf(), local.responsavelTecnico(),
                local.dataInicio(), local.dataPrevistaFim(), local.status());

        assertThat(aplicador().aplicar(doEscritorio(TipoOperacao.DELETE, excluida)))
                .isEqualTo(ResultadoAplicacao.APLICADO);

        assertThat(repos.obras().buscarPorId(local.id())).isEmpty();
        assertThat(repos.recebimentos().listarDepoisDe(null, 5)).singleElement()
                .satisfies(r -> assertThat(r.isExcluido()).isTrue());
    }

    @Test
    @DisplayName("versão do escritório mais antiga que a local é descartada")
    void deveDescartarQuandoLocalMaisNovo() {
        ObraDTO local = novaObra();
        ObraDTO velha = obraRemota(local.id(), "Edição velha", local.atualizadoEm().minusSeconds(30));

        assertThat(aplicador().aplicar(doEscritorio(TipoOperacao.UPDATE, velha)))
                .isEqualTo(ResultadoAplicacao.DESCARTADO_LWW);
        assertThat(repos.obras().buscarPorId(local.id())).contains(local);
    }

    @Test
    @DisplayName("etapa cuja obra ainda não chegou é falha recuperável")
    void deveFalharRecuperavelQuandoPaiAusente() {
        EtapaDTO orfa = Exemplos.etapa(Exemplos.id(), 1, 0);
        EtapaDTO comCarimbos = new EtapaDTO(Exemplos.id(), AGORA, AGORA, false, orfa.obraId(), orfa.nome(),
                orfa.ordem(), orfa.dataInicioPrevista(), orfa.dataFimPrevista(), orfa.percentualConcluido(),
                orfa.status());

        assertThatThrownBy(() -> aplicador().aplicar(doEscritorio(TipoOperacao.CREATE, comCarimbos)))
                .isInstanceOfSatisfying(FalhaAplicacaoException.class,
                        f -> assertThat(f.isRecuperavel()).isTrue())
                .hasMessageContaining("SQLite recusou Etapa");
    }

    @Test
    @DisplayName("evento originado no próprio canteiro é falha definitiva")
    void deveFalharDefinitivoQuandoEventoDoCanteiro() {
        EventoSincronizacao doCanteiro = EventoSincronizacao.criar(TipoOperacao.CREATE, Origem.BD1,
                obraRemota(Exemplos.id(), "x", AGORA), AGORA);

        assertThatThrownBy(() -> aplicador().aplicar(doCanteiro))
                .isInstanceOfSatisfying(FalhaAplicacaoException.class, f -> assertThat(f.isRecuperavel()).isFalse());
    }

    @Test
    @DisplayName("evento sem id ou com dados ilegíveis é falha definitiva")
    void deveFalharDefinitivoQuandoDadosInvalidos() {
        EventoSincronizacao semId = new EventoSincronizacao("e-1", NomesEntidade.OBRA, TipoOperacao.CREATE,
                Origem.BD2, "{}", AGORA, 1);
        EventoSincronizacao ilegivel = new EventoSincronizacao("e-2", NomesEntidade.OBRA, TipoOperacao.CREATE,
                Origem.BD2, "não é JSON", AGORA, 1);

        assertThatThrownBy(() -> aplicador().aplicar(semId))
                .isInstanceOfSatisfying(FalhaAplicacaoException.class, f -> assertThat(f.isRecuperavel()).isFalse());
        assertThatThrownBy(() -> aplicador().aplicar(ilegivel))
                .isInstanceOfSatisfying(FalhaAplicacaoException.class, f -> assertThat(f.isRecuperavel()).isFalse());
    }

    @Test
    @DisplayName("só fecha o banco quando é o dono dele")
    void deveFecharBancoSoQuandoDono() {
        new AplicadorSqlite(banco, false).close();

        assertThat(repos.obras().contar()).isZero();
    }
}
