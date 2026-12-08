package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Dados de exemplo para os testes do integrador. */
final class Eventos {

    static final Instant AGORA = Instant.parse("2026-12-08T13:00:00Z");

    private Eventos() {
    }

    static ObraDTO obra() {
        return new ObraDTO(UUID.randomUUID().toString(), AGORA, AGORA, false, "Residencial Ipê", "Rua 10",
                "Goiânia", "GO", null, LocalDate.of(2026, 1, 10), LocalDate.of(2027, 6, 30), StatusObra.PLANEJADA);
    }

    static EventoSincronizacao evento(Origem origem) {
        return EventoSincronizacao.criar(TipoOperacao.UPDATE, origem, obra(), AGORA);
    }
}
