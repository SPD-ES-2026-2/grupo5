package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.sincronizacao.Aplicador;
import br.ufg.inf.canteiro.comum.sincronizacao.FalhaAplicacaoException;
import br.ufg.inf.canteiro.comum.sincronizacao.ResultadoAplicacao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Coração do integrador: leva cada evento recebido até o banco oposto à sua origem.
 *
 * <ol>
 *   <li>desserializa o evento (mensagem inválida vai direto para as mensagens mortas);</li>
 *   <li>escolhe o {@link Aplicador} do banco de destino ({@code source.oposta()});</li>
 *   <li>descarta eventos repetidos ({@link RegistroIdempotencia});</li>
 *   <li>aplica; se falhar, agenda nova tentativa conforme a {@link PoliticaReprocessamento} ou, esgotadas as
 *       tentativas (ou se a falha for definitiva), envia para as mensagens mortas.</li>
 * </ol>
 *
 * <p>Não é seguro para várias threads: o {@link Integrador} chama sempre a partir de uma única thread, o que
 * também preserva a ordem dos eventos.</p>
 */
public class ProcessadorSincronizacao implements ProcessadorEventos {

    private static final Logger LOG = LoggerFactory.getLogger(ProcessadorSincronizacao.class);

    private final Map<Origem, Aplicador> aplicadores;
    private final RegistroIdempotencia idempotencia;
    private final FilaReprocessamento fila;
    private final PoliticaReprocessamento politica;
    private final EstatisticasIntegrador estatisticas;
    private final Clock relogio;

    /**
     * Cria o processador.
     *
     * @param aplicadores  aplicador de cada banco de destino (pode faltar algum)
     * @param idempotencia registro dos eventos já recebidos
     * @param fila         fila de reprocessamento e de mensagens mortas
     * @param politica     esperas entre tentativas
     * @param estatisticas contadores
     * @param relogio      relógio (UTC)
     */
    public ProcessadorSincronizacao(Map<Origem, Aplicador> aplicadores, RegistroIdempotencia idempotencia,
                                    FilaReprocessamento fila, PoliticaReprocessamento politica,
                                    EstatisticasIntegrador estatisticas, Clock relogio) {
        this.aplicadores = new EnumMap<>(Origem.class);
        this.aplicadores.putAll(Objects.requireNonNull(aplicadores, "aplicadores"));
        this.idempotencia = Objects.requireNonNull(idempotencia, "idempotencia");
        this.fila = Objects.requireNonNull(fila, "fila");
        this.politica = Objects.requireNonNull(politica, "politica");
        this.estatisticas = Objects.requireNonNull(estatisticas, "estatisticas");
        this.relogio = Objects.requireNonNull(relogio, "relogio");
    }

    /**
     * Processa uma mensagem recém-chegada do canal. Nunca lança exceção.
     *
     * @param canal    canal em que a mensagem chegou
     * @param mensagem JSON do evento
     */
    @Override
    public void processar(String canal, String mensagem) {
        estatisticas.recebido();
        EventoSincronizacao evento;
        try {
            evento = EventoSincronizacao.deJson(mensagem);
        } catch (RuntimeException e) {
            estatisticas.invalido();
            LOG.warn("Mensagem inválida no canal {}: {}", canal, e.getMessage());
            enviarParaMortas(mensagem, 0, "mensagem inválida: " + e.getMessage());
            return;
        }
        Aplicador aplicador = aplicadores.get(evento.source().oposta());
        if (aplicador == null) {
            estatisticas.semAplicador();
            LOG.warn("{} — sem aplicador instalado para {}; evento ignorado", descrever(evento),
                    evento.source().oposta());
            return;
        }
        if (!jaRecebido(evento)) {
            aplicar(aplicador, evento, mensagem, 0);
        }
    }

    /**
     * Tenta de novo um evento que tinha falhado. Nunca lança exceção.
     *
     * @param item evento e quantas vezes já falhou
     */
    public void reprocessar(ItemReprocessamento item) {
        EventoSincronizacao evento;
        try {
            evento = EventoSincronizacao.deJson(item.mensagem());
        } catch (RuntimeException e) {
            enviarParaMortas(item.mensagem(), item.falhas(), "mensagem inválida: " + e.getMessage());
            return;
        }
        Aplicador aplicador = aplicadores.get(evento.source().oposta());
        if (aplicador == null) {
            estatisticas.semAplicador();
            LOG.warn("{} — sem aplicador instalado para {}; reprocessamento ignorado", descrever(evento),
                    evento.source().oposta());
            return;
        }
        LOG.info("{} — reprocessando (falhas anteriores: {})", descrever(evento), item.falhas());
        aplicar(aplicador, evento, item.mensagem(), item.falhas());
    }

    private boolean jaRecebido(EventoSincronizacao evento) {
        try {
            if (idempotencia.marcarSeNovo(evento.eventId())) {
                return false;
            }
        } catch (RuntimeException e) {
            // sem como consultar, aplica: o "última escrita vence" torna a reaplicação inofensiva
            LOG.warn("Não foi possível consultar a idempotência de {}: {}", evento.eventId(), e.getMessage());
            return false;
        }
        estatisticas.duplicado();
        LOG.info("{} — evento repetido (eventId={}), descartado", descrever(evento), evento.eventId());
        return true;
    }

    private void aplicar(Aplicador aplicador, EventoSincronizacao evento, String mensagem, int falhasAnteriores) {
        try {
            ResultadoAplicacao resultado = aplicador.aplicar(evento);
            if (resultado == ResultadoAplicacao.DESCARTADO_LWW) {
                estatisticas.descartadoLww();
                LOG.info("{} — descartado: o destino já tem versão mais recente (última escrita vence)",
                        descrever(evento));
            } else {
                estatisticas.aplicado();
                LOG.info("{} — aplicado", descrever(evento));
            }
        } catch (FalhaAplicacaoException e) {
            tratarFalha(evento, mensagem, falhasAnteriores + 1, e.getMessage(), e.isRecuperavel());
        } catch (RuntimeException e) {
            tratarFalha(evento, mensagem, falhasAnteriores + 1, e.getClass().getSimpleName() + ": " + e.getMessage(),
                    true);
        }
    }

    private void tratarFalha(EventoSincronizacao evento, String mensagem, int falhas, String erro,
                             boolean recuperavel) {
        if (recuperavel && politica.permiteNovaTentativa(falhas)) {
            Duration espera = politica.esperaAposFalhas(falhas);
            Instant quando = relogio.instant().plus(espera);
            try {
                fila.agendar(new ItemReprocessamento(mensagem, falhas, erro), quando);
                estatisticas.reagendado();
                LOG.warn("{} — falhou ({}); nova tentativa em {} s (falha {} de {})", descrever(evento), erro,
                        espera.toSeconds(), falhas, politica.maximoReprocessamentos() + 1);
            } catch (RuntimeException e) {
                LOG.error("{} — falhou ({}) e não foi possível agendar nova tentativa: {}. Evento perdido.",
                        descrever(evento), erro, e.getMessage());
            }
            return;
        }
        LOG.error("{} — {} ({}); enviado para as mensagens mortas", descrever(evento),
                recuperavel ? "tentativas esgotadas" : "falha definitiva", erro);
        enviarParaMortas(mensagem, falhas, erro);
    }

    private void enviarParaMortas(String mensagem, int falhas, String erro) {
        try {
            fila.registrarMorta(new MensagemMorta(mensagem, falhas, erro, relogio.instant()));
            estatisticas.morto();
        } catch (RuntimeException e) {
            LOG.error("Não foi possível guardar a mensagem morta ({}): {}", erro, e.getMessage());
        }
    }

    private static String descrever(EventoSincronizacao evento) {
        String id;
        try {
            id = evento.dados().id();
        } catch (RuntimeException e) {
            id = "?";
        }
        return "[" + evento.source() + " → " + evento.source().oposta() + "] " + evento.operation() + " "
                + evento.entity() + " id=" + id;
    }
}
