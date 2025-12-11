package com.example.demoapi.controller;

import com.example.demoapi.config.TestSecurityConfig;
import com.example.demoapi.service.WeChatAuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ActiveProfiles("test")
@WebFluxTest(AuthController.class)
@Import(TestSecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private WeChatAuthService weChatAuthService;

    @Test
    void testLoginSuccess() {
        // 准备测试数据
        Map<String, String> tokens = new HashMap<>();
        tokens.put("access_token", "test_access_token");
        tokens.put("refresh_token", "test_refresh_token");

        // 模拟服务层行为
        when(weChatAuthService.login(anyString())).thenReturn(Mono.just(tokens));

        // 发送请求并验证结果
        webTestClient.post()
                .uri("/api/auth/login?code=test_code")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.code").isEqualTo(200)
                .jsonPath("$.data.access_token").isEqualTo("test_access_token")
                .jsonPath("$.data.refresh_token").isEqualTo("test_refresh_token");
    }

    @Test
    void testLoginFailure() {
        // 模拟服务层行为
        when(weChatAuthService.login(anyString())).thenReturn(Mono.error(new RuntimeException("登录失败")));

        // 发送请求并验证结果
        webTestClient.post()
                .uri("/api/auth/login?code=invalid_code")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo(500)
                .jsonPath("$.message").isEqualTo("登录失败");
    }

    @Test
    void testRefreshTokenSuccess() {
        // 准备测试数据
        Map<String, String> tokens = new HashMap<>();
        tokens.put("access_token", "new_access_token");
        tokens.put("refresh_token", "new_refresh_token");

        // 模拟服务层行为
        when(weChatAuthService.refreshTokens(anyString())).thenReturn(tokens);

        // 发送请求并验证结果
        webTestClient.post()
                .uri("/api/auth/refresh?refresh_token=test_refresh_token")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.code").isEqualTo(200)
                .jsonPath("$.data.access_token").isEqualTo("new_access_token")
                .jsonPath("$.data.refresh_token").isEqualTo("new_refresh_token");
    }

    @Test
    void testRefreshTokenFailure() {
        // 模拟服务层行为
        when(weChatAuthService.refreshTokens(anyString())).thenThrow(new RuntimeException("无效的refresh token"));

        // 发送请求并验证结果
        webTestClient.post()
                .uri("/api/auth/refresh?refresh_token=invalid_refresh_token")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo(500)
                .jsonPath("$.message").isEqualTo("无效的refresh token");
    }

    @Test
    void testLogoutSuccess() {
        // 模拟服务层行为
        when(weChatAuthService.refreshTokens(anyString())).thenReturn(new HashMap<>());

        // 发送请求并验证结果
        webTestClient.post()
                .uri("/api/auth/logout?access_token=test_access_token&refresh_token=test_refresh_token")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.code").isEqualTo(200)
                .jsonPath("$.message").isEqualTo("注销成功");
    }
}