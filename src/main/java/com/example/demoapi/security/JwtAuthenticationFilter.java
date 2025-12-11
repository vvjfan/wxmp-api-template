package com.example.demoapi.security;

import com.example.demoapi.service.WeChatAuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Collections;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter implements WebFilter {

    private final WeChatAuthService weChatAuthService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        
        // 获取Authorization头
        String authorizationHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        
        // 如果没有Authorization头或者不是Bearer token格式，则跳过认证
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return chain.filter(exchange);
        }
        
        // 提取token
        String token = authorizationHeader.substring(7);
        
        // 验证token并获取用户ID
        try {
            Long userId = weChatAuthService.validateToken(token);
            
            // 创建认证对象
            Authentication authentication = new UsernamePasswordAuthenticationToken(
                    userId, 
                    null, 
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
            );
            
            // 创建安全上下文并继续过滤器链
            return chain.filter(exchange)
                    .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(
                            Mono.just(new SecurityContextImpl(authentication))));
        } catch (Exception e) {
            log.warn("JWT token验证失败: {}", e.getMessage());
            // 如果token无效，仍然继续过滤器链（让后续的访问控制决定是否允许访问）
            return chain.filter(exchange);
        }
    }
}