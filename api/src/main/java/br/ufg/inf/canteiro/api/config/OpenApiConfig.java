package br.ufg.inf.canteiro.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Metadados da documentação OpenAPI (Swagger UI em {@code /swagger-ui.html}).
 */
@Configuration
public class OpenApiConfig {

    /**
     * Construtor usado pelo Spring.
     */
    public OpenApiConfig() {
        // sem estado inicial
    }

    /**
     * Descrição geral da API exibida no Swagger UI.
     *
     * @return definição OpenAPI
     */
    @Bean
    public OpenAPI canteiroOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Canteiro — API do escritório")
                .version("1.0.0")
                .description("Diário de obra: obras, alvarás, etapas, ocorrências, funcionários, alocações, "
                        + "materiais e consumos. Cada escrita publica um evento de sincronização (origem BD2) "
                        + "no Redis. Erros no formato RFC 9457 (ProblemDetail)."));
    }
}
