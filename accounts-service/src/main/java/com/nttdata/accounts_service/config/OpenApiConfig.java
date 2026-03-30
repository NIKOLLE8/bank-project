package com.nttdata.accounts_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

/**
 * OpenApiConfig - Configuración de la documentación Swagger / OpenAPI 3.0.
 *
 * <p>Define los metadatos globales que aparecen en la interfaz de Swagger UI
 * (accessible en {@code /swagger-ui.html} o {@code /swagger-ui/index.html}).
 * Permite a los consumidores de la API conocer su propósito, versión y contacto
 * responsable sin necesidad de revisar el código fuente.</p>
 *
 * <p>Utiliza la librería {@code springdoc-openapi} que auto-escanea los
 * controladores anotados con {@code @RestController} y genera la especificación
 * OpenAPI 3.0 de forma automática.</p>
 */

// @Configuration: Indica que esta clase contiene definiciones de beans de Spring.
// Equivalente a un archivo XML de configuración de Spring, pero en Java.
@Configuration
public class OpenApiConfig {

    /**
     * Define el bean principal de configuración de OpenAPI para el accounts-service.
     *
     * <p>Este bean es detectado automáticamente por SpringDoc y utilizado para
     * completar la sección "info" del documento OpenAPI generado, visible en
     * el encabezado de Swagger UI.</p>
     *
     * @return Instancia de {@link OpenAPI} con los metadatos del accounts-service.
     */
    // @Bean: Registra el valor retornado por este método como un bean en el contexto de Spring.
    // SpringDoc lo detecta automáticamente para personalizar la documentación generada.
    @Bean
    public OpenAPI accountsOpenApi() {
        return new OpenAPI()
                // .info(): Sección de información general de la API visible en Swagger UI
                .info(new Info()
                        // Título de la API mostrado como cabecera en Swagger UI
                        .title("Accounts Service API")
                        // Versión del contrato de la API (útil para versionado semántico)
                        .version("1.0")
                        // Descripción breve del propósito del microservicio
                        .description("Reactive API for Accounts Service")
                        // Información de contacto del equipo responsable de la API
                        .contact(new Contact()
                                // Nombre del equipo o proyecto responsable del mantenimiento
                                .name("Bank Proyect")));
    }
}
