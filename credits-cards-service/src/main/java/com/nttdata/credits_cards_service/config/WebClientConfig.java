package com.nttdata.credits_cards_service.config;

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
 * <p>Provee un {@link WebClient.Builder} compartido con:
 * <ul>
 *   <li><b>Load balancing:</b> mediante {@link LoadBalancedExchangeFilterFunction}
 *       para resolver nombres lógicos de servicio en Eureka.</li>
 *   <li><b>Timeout de respuesta:</b> 2 segundos para evitar bloqueos.</li>
 * </ul>
 *
 * <p>Este bean es inyectado en {@code CustomerClient} y {@code TransactionClient}.
 */
@Configuration
public class WebClientConfig {

    /**
     * Crea y registra el bean {@link WebClient.Builder} con load balancing
     * y timeout de respuesta de 2 segundos.
     *
     * @param filterFunction función de filtro de load balancing de Spring Cloud
     * @return {@link WebClient.Builder} preconfigurado para uso entre microservicios
     */
    @Bean
    public WebClient.Builder webClientBuilder(
            LoadBalancedExchangeFilterFunction filterFunction) {

        // Configura el cliente HTTP reactivo con timeout de 2 segundos
        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofSeconds(2));

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                // Los nombres lógicos se resolverán automáticamente vía Eureka
                .filter(filterFunction);
    }
}
