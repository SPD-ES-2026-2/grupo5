package br.ufg.inf.canteiro.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Ponto de entrada da API do escritório.
 */
@SpringBootApplication
public class CanteiroApiApplication {

    /**
     * Construtor usado pelo Spring.
     */
    public CanteiroApiApplication() {
        // sem estado inicial
    }

    /**
     * Inicia a aplicação Spring Boot.
     *
     * @param args argumentos de linha de comando
     */
    public static void main(String[] args) {
        SpringApplication.run(CanteiroApiApplication.class, args);
    }
}
