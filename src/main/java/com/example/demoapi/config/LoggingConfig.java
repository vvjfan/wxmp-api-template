package com.example.demoapi.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import lombok.extern.slf4j.Slf4j;

@Configuration
@Slf4j
public class LoggingConfig implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        long startTime = System.currentTimeMillis();
        String path = exchange.getRequest().getPath().value();
        String method = exchange.getRequest().getMethod().name();
        
        log.info("Incoming request: {} {}", method, path);
        
        return chain.filter(exchange)
                .doOnSuccess(aVoid -> {
                    long duration = System.currentTimeMillis() - startTime;
                    log.info("Completed request: {} {} - Status: {} - Duration: {}ms", 
                            method, path, 
                            exchange.getResponse().getStatusCode(), 
                            duration);
                })
                .doOnError(throwable -> {
                    long duration = System.currentTimeMillis() - startTime;
                    log.error("Failed request: {} {} - Duration: {}ms - Error: {}", 
                            method, path, 
                            duration, 
                            throwable.getMessage());
                });
    }
}