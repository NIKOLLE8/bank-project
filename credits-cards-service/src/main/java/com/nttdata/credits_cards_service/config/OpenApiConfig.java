package com.nttdata.credits_cards_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

/**
 * Configuración de SpringDoc OpenAPI (Swagger) para el servicio de tarjetas
 * de crédito.
 *
 * <p>Define los metadatos generales de la documentación de la API REST,
 * visibles en Swagger UI ({@code /swagger-ui.html}).
 *
 * @see <a href="https://springdoc.org/">SpringDoc OpenAPI</a>
 */
@Configuration
public class OpenApiConfig {

    /**
     * Crea y registra el bean {@link OpenAPI} con los metadatos del servicio
     * de tarjetas de crédito.
     *
     * <p>Incluye título, versión, descripción y datos de contacto
     * para la generación automática de la documentación interactiva.
     *
     * @return instancia de {@link OpenAPI} configurada para el servicio
     */
    @Bean
    public OpenAPI creditsCardsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Credits Cards Service API")
                        .version("1.0")
                        .description("Reactive API for Credits Cards Service")
                        .contact(new Contact()
                                .name("Bank Proyect")));
    }
}
