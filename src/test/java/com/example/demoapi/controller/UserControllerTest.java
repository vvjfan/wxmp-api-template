package com.example.demoapi.controller;

import com.example.demoapi.config.TestSecurityConfig;
import com.example.demoapi.dto.UserProfileDto;
import com.example.demoapi.dto.UserUpdateDto;
import com.example.demoapi.service.WeChatAuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ActiveProfiles("test")
@WebFluxTest(UserController.class)
@Import(TestSecurityConfig.class)
class UserControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private WeChatAuthService weChatAuthService;

    @Test
    void testGetUserProfileSuccess() {
        // 准备测试数据
        UserProfileDto profileDto = new UserProfileDto();
        profileDto.setId(1L);
        profileDto.setOpenid("test_openid");
        profileDto.setNickname("Test User");
        profileDto.setAvatarUrl("http://example.com/avatar.jpg");
        profileDto.setGender("male");
        profileDto.setCity("Test City");
        profileDto.setProvince("Test Province");
        profileDto.setCountry("Test Country");
        profileDto.setCreatedAt(LocalDateTime.now());
        profileDto.setUpdatedAt(LocalDateTime.now());

        // 模拟服务层行为
        when(weChatAuthService.validateToken(anyString())).thenReturn(1L);
        when(weChatAuthService.getUserProfile(anyLong())).thenReturn(profileDto);

        // 发送请求并验证结果
        webTestClient.get()
                .uri("/api/user/profile")
                .header("Authorization", "Bearer test_token")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.code").isEqualTo(200)
                .jsonPath("$.data.id").isEqualTo(1)
                .jsonPath("$.data.openid").isEqualTo("test_openid")
                .jsonPath("$.data.nickname").isEqualTo("Test User");
    }

    @Test
    void testGetUserProfileFailure() {
        // 模拟服务层行为
        when(weChatAuthService.validateToken(anyString())).thenThrow(new RuntimeException("无效的token"));

        // 发送请求并验证结果
        webTestClient.get()
                .uri("/api/user/profile")
                .header("Authorization", "Bearer invalid_token")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo(500)
                .jsonPath("$.message").isEqualTo("无效的token");
    }

    @Test
    void testUpdateUserProfileSuccess() {
        // 准备测试数据
        UserProfileDto profileDto = new UserProfileDto();
        profileDto.setId(1L);
        profileDto.setOpenid("test_openid");
        profileDto.setNickname("Updated User");
        profileDto.setAvatarUrl("http://example.com/new-avatar.jpg");
        profileDto.setGender("female");
        profileDto.setCity("Updated City");
        profileDto.setProvince("Updated Province");
        profileDto.setCountry("Updated Country");
        profileDto.setCreatedAt(LocalDateTime.now());
        profileDto.setUpdatedAt(LocalDateTime.now());

        UserUpdateDto updateDto = new UserUpdateDto();
        updateDto.setNickname("Updated User");
        updateDto.setAvatarUrl("http://example.com/new-avatar.jpg");
        updateDto.setGender("female");
        updateDto.setCity("Updated City");
        updateDto.setProvince("Updated Province");
        updateDto.setCountry("Updated Country");

        // 模拟服务层行为
        when(weChatAuthService.validateToken(anyString())).thenReturn(1L);
        when(weChatAuthService.updateUserProfile(anyLong(), any(UserUpdateDto.class))).thenReturn(profileDto);

        // 发送请求并验证结果
        webTestClient.put()
                .uri("/api/user/profile")
                .header("Authorization", "Bearer test_token")
                .bodyValue(updateDto)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.code").isEqualTo(200)
                .jsonPath("$.data.nickname").isEqualTo("Updated User")
                .jsonPath("$.data.avatarUrl").isEqualTo("http://example.com/new-avatar.jpg");
    }

    @Test
    void testUpdateUserProfileFailure() {
        UserUpdateDto updateDto = new UserUpdateDto();
        updateDto.setNickname("Updated User");

        // 模拟服务层行为
        when(weChatAuthService.validateToken(anyString())).thenThrow(new RuntimeException("无效的token"));

        // 发送请求并验证结果
        webTestClient.put()
                .uri("/api/user/profile")
                .header("Authorization", "Bearer invalid_token")
                .bodyValue(updateDto)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo(500)
                .jsonPath("$.message").isEqualTo("无效的token");
    }
}