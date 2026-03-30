package com.nttdata.accounts_service.config;

import java.time.Duration;

import org.springframework.cloud.client.loadbalancer.reactive.LoadBalancedExchangeFilterFunction;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.netty.http.client.HttpClient;


/**
 * WebClientConfig - Configuración del cliente HTTP reactivo para la comunicación entre microservicios.
 *
 * <p>Provee un bean de {@link WebClient.Builder} configurado con soporte de
 * <strong>client-side load balancing</strong>, permitiendo que las URLs lógicas de Eureka
 * (e.g., {@code http://CUSTOMERS-SERVICE}) sean resueltas automáticamente a instancias
 * reales en tiempo de ejecución.</p>
 *
 * <p>Este builder es inyectado en los clientes HTTP del servicio
 * ({@code CustomerClient}, {@code CreditCardClient}, {@code TransactionClient})
 * para centralizar la configuración de comunicación inter-servicios.</p>
 */

// @Configuration: Declara esta clase como fuente de definiciones de beans de Spring.
// Spring la procesa al arrancar el contenedor IoC y registra los métodos @Bean.
@Configuration
public class WebClientConfig {

    /**
     * Crea y registra un {@link WebClient.Builder} con load balancing reactivo habilitado.
     *
     * <p>A diferencia del enfoque imperativo que usa {@code @LoadBalanced} sobre
     * {@code RestTemplate}, en el stack reactivo el load balancing se aplica mediante
     * un {@link LoadBalancedExchangeFilterFunction}. Este filtro intercepta cada petición
     * del WebClient y resuelve el nombre lógico del servicio (registrado en Eureka)
     * a una IP y puerto concretos antes de enviar la solicitud HTTP.</p>
     *
     * <p><strong>Flujo de resolución:</strong><br>
     * {@code http://CUSTOMERS-SERVICE/api/customers/123}
     * → Eureka registry lookup
     * → {@code http://192.168.1.10:8081/api/customers/123}</p>
     *
     * @param filterFunction Filtro reactivo de load balancing, auto-configurado por
     *                       Spring Cloud cuando Eureka y el starter de load balancer
     *                       están en el classpath.
     * @return {@link WebClient.Builder} preconfigurado con el filtro de load balancing,
     *         listo para ser inyectado en los clientes HTTP del servicio.
     */
    // @Bean: Registra el WebClient.Builder retornado como singleton en el contexto de Spring.
    // Todos los componentes que lo inyecten (@RequiredArgsConstructor) obtendrán la misma instancia.
    @Bean
    public WebClient.Builder webClientBuilder(
            // LoadBalancedExchangeFilterFunction: filtro reactivo (no bloqueante) que intercepta
            // las peticiones del WebClient y aplica la resolución de nombres a través del
            // load balancer de Spring Cloud (integrado con Eureka).
            // Nota: usar @LoadBalanced directamente no funciona con WebClient en el stack reactivo;
            // se debe aplicar el filtro de esta forma para mantener la naturaleza no bloqueante.
            LoadBalancedExchangeFilterFunction filterFunction) {

        // Configuración del cliente HTTP reactivo para la comunicación entre microservicios.
        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofSeconds(2));

        return WebClient.builder()
                // Aplica el filtro de load balancing al builder;
                // cada instancia de WebClient creada desde este builder
                // heredará automáticamente la capacidad de resolver nombres lógicos de Eureka.
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .filter(filterFunction);
    }
}
