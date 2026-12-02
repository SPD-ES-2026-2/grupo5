package br.ufg.inf.canteiro.desktop.sync;

import java.util.ArrayList;
import java.util.List;

/**
 * Redis de mentira: guarda as mensagens publicadas e pode simular indisponibilidade a partir da n-ésima chamada.
 */
class PublicadorRedisFake implements PublicadorRedis {

    final List<String> canais = new ArrayList<>();
    final List<String> mensagens = new ArrayList<>();
    boolean online = true;
    int falharAposPublicacoes = Integer.MAX_VALUE;
    int pings;
    boolean fechado;

    @Override
    public long publicar(String canal, String mensagem) {
        if (!online || mensagens.size() >= falharAposPublicacoes) {
            throw new RedisIndisponivelException("Connection refused", null);
        }
        canais.add(canal);
        mensagens.add(mensagem);
        return 1;
    }

    @Override
    public boolean disponivel() {
        pings++;
        return online;
    }

    @Override
    public void close() {
        fechado = true;
    }
}
