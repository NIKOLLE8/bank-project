package com.nttdata.credits_products_service.config;

import java.time.Duration;

import org.springframework.cloud.client.loadbalancer.reactive.LoadBalancedExchangeFilterFunction;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.netty.http.client.HttpClient;

/**
 * Configuración del {@link WebClient} para la comunicación reactiva entre
 * microservicios del sistema bancario.
 *
 * <p>Provee un {@link WebClient.Builder} compartido que integra:
 * <ul>
 *   <li><b>Load balancing:</b> mediante {@link LoadBalancedExchangeFilterFunction},
 *       permite resolver nombres lógicos de servicio registrados en Eureka.</li>
 *   <li><b>Timeout de respuesta:</b> configurado en 2 segundos para evitar
 *       bloqueos en llamadas a servicios remotos.</li>
 * </ul>
 *
 * <p>Este bean es inyectado en los clientes {@code CustomerClient} y
 * {@code TransactionClient} para realizar las peticiones HTTP reactivas.
 */
@Configuration
public class WebClientConfig {

    /**
     * Crea y registra el bean {@link WebClient.Builder} con load balancing y
     * timeout configurados.
     *
     * <p>Al usar {@link LoadBalancedExchangeFilterFunction} como filtro, cada
     * instancia de {@link WebClient} construida a partir de este builder
     * resolverá automáticamente los nombres lógicos de los servicios en Eureka,
     * distribuyendo la carga entre las instancias disponibles.
     *
     * @param filterFunction función de filtro de load balancing inyectada por Spring Cloud
     * @return {@link WebClient.Builder} preconfigurado con timeout y load balancing
     */
    @Bean
    public WebClient.Builder webClientBuilder(
            LoadBalancedExchangeFilterFunction filterFunction) {

        // Configura el cliente HTTP reactivo con un timeout de respuesta de 2 segundos
        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofSeconds(2));

        return WebClient.builder()
                // Aplica el conector HTTP reactivo con el timeout configurado
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                // Aplica el filtro de load balancing para resolución de nombres en Eureka
                .filter(filterFunction);
    }
}
