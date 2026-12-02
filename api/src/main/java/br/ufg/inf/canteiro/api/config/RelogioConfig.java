package br.ufg.inf.canteiro.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Relógio injetável da aplicação. Os carimbos de tempo ({@code Instant}) são sempre UTC; o fuso só define o que
 * é "hoje" nas regras de data (consumo não futuro, situação do alvará, alocações vigentes).
 */
@Configuration
public class RelogioConfig {

    /**
     * Construtor usado pelo Spring.
     */
    public RelogioConfig() {
        // sem estado inicial
    }

    /**
     * Relógio do sistema no fuso configurado ({@code canteiro.fuso-horario}, padrão {@code America/Sao_Paulo}).
     *
     * @param fuso identificador do fuso horário
     * @return relógio usado pelos serviços
     */
    @Bean
    public Clock relogio(@Value("${canteiro.fuso-horario:America/Sao_Paulo}") String fuso) {
        return Clock.system(ZoneId.of(fuso));
    }
}
