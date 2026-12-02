package br.ufg.inf.canteiro.api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Liga as tarefas agendadas: reenvio do outbox (a cada 15 s) e criação dos índices do MongoDB
 * (repetida até dar certo, para a API subir mesmo com o banco fora do ar).
 */
@Configuration
@EnableScheduling
public class AgendamentoConfig {

    /**
     * Construtor usado pelo Spring.
     */
    public AgendamentoConfig() {
        // sem estado inicial
    }
}
