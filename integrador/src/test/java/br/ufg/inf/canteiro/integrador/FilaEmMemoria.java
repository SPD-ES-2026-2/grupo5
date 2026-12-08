package br.ufg.inf.canteiro.integrador;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;

/** Fila de reprocessamento em memória, para testes sem Redis. */
class FilaEmMemoria implements FilaReprocessamento {

    record Agendado(ItemReprocessamento item, Instant quando) {
    }

    final List<Agendado> agendados = new ArrayList<>();
    final LinkedList<MensagemMorta> mortas = new LinkedList<>();

    @Override
    public synchronized void agendar(ItemReprocessamento item, Instant quando) {
        agendados.add(new Agendado(item, quando));
    }

    @Override
    public synchronized List<ItemReprocessamento> retirarVencidos(Instant agora, int limite) {
        List<Agendado> vencidos = agendados.stream().filter(a -> !a.quando().isAfter(agora))
                .sorted(Comparator.comparing(Agendado::quando)).limit(limite).toList();
        agendados.removeAll(vencidos);
        return vencidos.stream().map(Agendado::item).toList();
    }

    @Override
    public synchronized long pendentes() {
        return agendados.size();
    }

    @Override
    public synchronized void registrarMorta(MensagemMorta mensagem) {
        mortas.addFirst(mensagem);
    }

    @Override
    public synchronized List<MensagemMorta> listarMortas() {
        return List.copyOf(mortas);
    }

    @Override
    public synchronized int reenviarMortas(Instant agora) {
        int n = mortas.size();
        mortas.forEach(m -> agendar(new ItemReprocessamento(m.mensagem(), 0, m.erro()), agora));
        mortas.clear();
        return n;
    }
}
