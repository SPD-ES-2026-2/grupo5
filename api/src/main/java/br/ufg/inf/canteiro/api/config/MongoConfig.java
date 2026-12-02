package br.ufg.inf.canteiro.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions.BigDecimalRepresentation;

/**
 * Conversões do Spring Data MongoDB.
 *
 * <p>{@code BigDecimal} é gravado como {@code Decimal128} (decimal exato, preserva a escala) e as datas usam os
 * codecs nativos do driver, que gravam {@code LocalDate} como meia-noite UTC — independente do fuso da máquina,
 * o que facilita o integrador (etapa 2) ler e escrever as mesmas datas com o driver puro.</p>
 */
@Configuration
public class MongoConfig {

    /**
     * Construtor usado pelo Spring.
     */
    public MongoConfig() {
        // sem estado inicial
    }

    /**
     * Conversões personalizadas, substituindo as padrão do Spring Boot.
     *
     * @return conversões com {@code Decimal128} e codecs nativos de data/hora
     */
    @Bean
    public MongoCustomConversions mongoCustomConversions() {
        return MongoCustomConversions.create(adaptador -> adaptador
                .useNativeDriverJavaTimeCodecs()
                .bigDecimal(BigDecimalRepresentation.DECIMAL128));
    }
}
