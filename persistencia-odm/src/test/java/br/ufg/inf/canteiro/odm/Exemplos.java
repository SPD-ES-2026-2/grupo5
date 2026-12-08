package br.ufg.inf.canteiro.odm;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dominio.TipoOcorrencia;
import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Dados de exemplo para os testes do ODM. */
final class Exemplos {

    static final Instant AGORA = Instant.parse("2026-12-08T13:00:00.123Z");
    static final LocalDate HOJE = LocalDate.of(2026, 12, 8);

    private Exemplos() {
    }

    static String id() {
        return UUID.randomUUID().toString();
    }

    static ObraDTO obra(String id, String nome, Instant atualizadoEm) {
        return new ObraDTO(id, AGORA, atualizadoEm, false, nome, "Rua 10", "Goiânia", "GO", "Eng. Ana",
                HOJE.minusMonths(1), HOJE.plusYears(1), StatusObra.EM_ANDAMENTO);
    }

    static ObraDTO obra() {
        return obra(id(), "Residencial Ipê", AGORA);
    }

    static AlvaraDTO alvara(String obraId, Instant atualizadoEm) {
        return new AlvaraDTO(id(), AGORA, atualizadoEm, false, obraId, "ALV-2026/0042", "Prefeitura", HOJE,
                HOJE.plusYears(1));
    }

    static EtapaDTO etapa(String obraId, int ordem) {
        return new EtapaDTO(id(), AGORA, AGORA, false, obraId, "Fundação", ordem, HOJE, HOJE.plusDays(30), 40,
                StatusEtapa.EM_ANDAMENTO);
    }

    static List<RegistroSincronizavel> umDeCada() {
        ObraDTO obra = obra();
        EtapaDTO etapa = etapa(obra.id(), 1);
        FuncionarioDTO funcionario = new FuncionarioDTO(id(), AGORA, AGORA, false, "José", "52998224725",
                Funcao.PEDREIRO, null, true);
        MaterialDTO material = new MaterialDTO(id(), AGORA, AGORA, false, "Cimento", Unidade.SACO,
                new BigDecimal("35.90"));
        return List.of(obra, alvara(obra.id(), AGORA), etapa,
                new OcorrenciaDTO(id(), AGORA, AGORA, false, etapa.id(), AGORA.minusSeconds(3600),
                        TipoOcorrencia.CHUVA, Gravidade.MEDIA, "Chuva forte", 1),
                funcionario,
                new AlocacaoDTO(id(), AGORA, AGORA, false, funcionario.id(), obra.id(), Funcao.PEDREIRO, HOJE, null),
                material,
                new ConsumoDTO(id(), AGORA, AGORA, false, material.id(), etapa.id(), HOJE, new BigDecimal("10.500"),
                        new BigDecimal("35.90")));
    }

    static EventoSincronizacao doCanteiro(TipoOperacao operacao, RegistroSincronizavel dto) {
        return EventoSincronizacao.criar(operacao, Origem.BD1, dto, AGORA);
    }
}
