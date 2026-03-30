package com.nttdata.credits_products_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

/**
 * Configuración de SpringDoc OpenAPI (Swagger) para el servicio de créditos.
 *
 * <p>Define los metadatos generales de la documentación de la API REST,
 * como el título, versión, descripción y datos de contacto. Estos valores
 * se visualizan en la interfaz de Swagger UI disponible en
 * {@code /swagger-ui.html}.
 *
 * @see <a href="https://springdoc.org/">SpringDoc OpenAPI</a>
 */
@Configuration
public class OpenApiConfig {

    /**
     * Crea y registra el bean {@link OpenAPI} con la información del servicio de créditos.
     *
     * <p>Este bean es detectado automáticamente por SpringDoc para generar
     * la documentación interactiva de la API. Incluye:
     * <ul>
     *   <li><b>Título:</b> Credits Products Service API</li>
     *   <li><b>Versión:</b> 1.0</li>
     *   <li><b>Descripción:</b> API reactiva para la gestión de productos de crédito</li>
     *   <li><b>Contacto:</b> Bank Proyect</li>
     * </ul>
     *
     * @return instancia de {@link OpenAPI} configurada con los metadatos del servicio
     */
    @Bean
    public OpenAPI creditsProductsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Credits Products Service API")
                        .version("1.0")
                        .description("Reactive API for Credits Products Service")
                        .contact(new Contact()
                                .name("Bank Proyect")));
    }
}
