package br.ufg.inf.canteiro.desktop.sync;

import br.ufg.inf.canteiro.orm.sincronizacao.RepositorioRecebimentos;

import java.time.Instant;
import java.util.Objects;

/**
 * Acompanha as alterações que chegaram do escritório (gravadas pelo integrador no SQLite) para a janela avisar o
 * usuário: "3 alterações recebidas do escritório · Atualizar tela".
 *
 * <p>As telas abertas não são recarregadas sozinhas (o usuário pode estar no meio de um formulário); o aviso
 * conta os recebimentos posteriores à última vez em que o usuário os viu ({@link #marcarVistos()}). Ao abrir o
 * programa, só contam os recebimentos a partir daquele instante: o que chegou antes já aparece nas telas.</p>
 *
 * <p>{@link #contarNovos()} pode rodar numa thread de fundo e {@link #marcarVistos()} na thread da interface.</p>
 */
public class MonitorRecebimentos {

    private final RepositorioRecebimentos recebimentos;
    private volatile Instant vistosAte;
    private volatile Instant ultimoContado;

    /**
     * Cria o monitor.
     *
     * @param recebimentos repositório de recebimentos do SQLite
     * @param inicio       instante a partir do qual os recebimentos contam como novos (normalmente a abertura
     *                     do programa)
     */
    public MonitorRecebimentos(RepositorioRecebimentos recebimentos, Instant inicio) {
        this.recebimentos = Objects.requireNonNull(recebimentos, "recebimentos");
        this.vistosAte = Objects.requireNonNull(inicio, "inicio");
        this.ultimoContado = inicio;
    }

    /**
     * Conta as alterações recebidas depois da última vez em que foram vistas (consulta o banco).
     *
     * @return quantidade de alterações novas
     */
    public long contarNovos() {
        Instant ultimo = recebimentos.ultimoInstante();
        if (ultimo != null && ultimo.isAfter(ultimoContado)) {
            ultimoContado = ultimo;
        }
        return recebimentos.contarDepoisDe(vistosAte);
    }

    /**
     * Marca como vistas as alterações contadas até agora; as que chegarem depois voltam a acender o aviso.
     */
    public void marcarVistos() {
        vistosAte = ultimoContado;
    }

    /**
     * Instante até o qual as alterações já foram vistas.
     *
     * @return instante de corte (exclusivo) da contagem
     */
    public Instant vistosAte() {
        return vistosAte;
    }
}
