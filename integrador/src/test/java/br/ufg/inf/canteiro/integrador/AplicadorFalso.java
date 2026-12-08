package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.sincronizacao.Aplicador;
import br.ufg.inf.canteiro.comum.sincronizacao.ResultadoAplicacao;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/** Aplicador de teste: devolve as respostas programadas, na ordem, e guarda os eventos recebidos. */
class AplicadorFalso implements Aplicador {

    private final Origem banco;
    private final Deque<Function<EventoSincronizacao, ResultadoAplicacao>> respostas = new ArrayDeque<>();
    final List<EventoSincronizacao> recebidos = new CopyOnWriteArrayList<>();
    boolean fechado;

    AplicadorFalso(Origem banco) {
        this.banco = banco;
    }

    AplicadorFalso responder(Function<EventoSincronizacao, ResultadoAplicacao> resposta) {
        respostas.add(resposta);
        return this;
    }

    @Override
    public Origem banco() {
        return banco;
    }

    @Override
    public ResultadoAplicacao aplicar(EventoSincronizacao evento) {
        recebidos.add(evento);
        Function<EventoSincronizacao, ResultadoAplicacao> resposta = respostas.isEmpty() ? e -> ResultadoAplicacao.APLICADO
                : respostas.poll();
        return resposta.apply(evento);
    }

    @Override
    public void close() {
        fechado = true;
    }

    static Function<EventoSincronizacao, ResultadoAplicacao> lancar(RuntimeException e) {
        return evento -> {
            throw e;
        };
    }

    List<EventoSincronizacao> recebidos() {
        return List.copyOf(recebidos);
    }
}
