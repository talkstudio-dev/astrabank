package com.astrabank.apigateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.function.Function;

@Configuration
public class GatewayRoutesConfig {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder b) {
        return b.routes()
                .route("accounts", r -> r.path("/api/accounts/**")
                        .filters(f -> f.stripPrefix(2))
                        .uri("lb://account-service"))
                .route("payments", r -> r.path("/api/payments/**")
                        .filters(f -> f.stripPrefix(2))
                        .uri("lb://payment-service"))
                .route("fraud", r -> r.path("/api/fraud/**")
                        .filters(f -> f.stripPrefix(2))
                        .uri("lb://fraud-service"))
                .build();
    }

    // KeyResolver bean name must match config-repo/api-gateway.yml
    @Bean(name = "ipKeyResolver")
    public Function<ServerWebExchange, Mono<String>> ipKeyResolver() {
        return exchange -> Mono.justOrEmpty(exchange.getRequest().getRemoteAddress())
                .map(addr -> addr.getAddress().getHostAddress())
                .defaultIfEmpty("unknown");
    }


}
