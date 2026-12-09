package br.ufg.inf.canteiro.desktop.sync;

import java.util.ArrayList;
import java.util.List;

/**
 * Redis de mentira: guarda as mensagens publicadas, pode simular indisponibilidade a partir da n-ésima chamada e
 * simular o canal sem assinantes (integrador fora do ar).
 */
class PublicadorRedisFake implements PublicadorRedis {

    final List<String> canais = new ArrayList<>();
    final List<String> mensagens = new ArrayList<>();
    boolean online = true;
    long assinantes = 1;
    int falharAposPublicacoes = Integer.MAX_VALUE;
    int pings;
    boolean fechado;

    @Override
    public long publicar(String canal, String mensagem) {
        if (!online || mensagens.size() >= falharAposPublicacoes) {
            throw new RedisIndisponivelException("Connection refused", null);
        }
        if (assinantes == 0) {
            return 0; // ninguém escutava: o Redis descarta a mensagem
        }
        canais.add(canal);
        mensagens.add(mensagem);
        return assinantes;
    }

    @Override
    public long assinantes(String canal) {
        if (!online) {
            throw new RedisIndisponivelException("Connection refused", null);
        }
        return assinantes;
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
