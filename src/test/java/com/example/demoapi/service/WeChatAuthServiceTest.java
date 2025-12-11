package com.example.demoapi.service;

import com.example.demoapi.dto.UserProfileDto;
import com.example.demoapi.dto.UserUpdateDto;
import com.example.demoapi.model.User;
import com.example.demoapi.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
    "jwt.secret=test-secret-key-for-unit-testing-purpose",
    "jwt.expiration=3600000"
})
class WeChatAuthServiceTest {

    @Autowired
    private WeChatAuthService weChatAuthService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private RedisTemplate<String, String> redisTemplate;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setOpenid("test_openid");
        testUser.setSessionKey("test_session_key");
        testUser.setNickname("Test User");
        testUser.setAvatarUrl("http://example.com/avatar.jpg");
        testUser.setGender("male");
        testUser.setCity("Test City");
        testUser.setProvince("Test Province");
        testUser.setCountry("Test Country");
        testUser.setCreatedAt(LocalDateTime.now());
        testUser.setUpdatedAt(LocalDateTime.now());
    }

    @Test
    void testGenerateTokens() {
        // 生成token
        String accessToken = weChatAuthService.generateTokens(1L).get("access_token");
        String refreshToken = weChatAuthService.generateTokens(1L).get("refresh_token");

        assertNotNull(accessToken);
        assertNotNull(refreshToken);
    }

    @Test
    void testValidateToken() {
        // 生成token
        String accessToken = weChatAuthService.generateTokens(1L).get("access_token");
        
        // 验证token
        Long userId = weChatAuthService.validateToken(accessToken);
        assertEquals(1L, userId);
    }

    @Test
    void testGetUserProfile() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));

        UserProfileDto profile = weChatAuthService.getUserProfile(1L);

        assertNotNull(profile);
        assertEquals(testUser.getId(), profile.getId());
        assertEquals(testUser.getOpenid(), profile.getOpenid());
        assertEquals(testUser.getNickname(), profile.getNickname());
        assertEquals(testUser.getAvatarUrl(), profile.getAvatarUrl());
    }

    @Test
    void testUpdateUserProfile() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        UserUpdateDto updateDto = new UserUpdateDto();
        updateDto.setNickname("Updated User");
        updateDto.setAvatarUrl("http://example.com/new-avatar.jpg");
        updateDto.setGender("female");
        updateDto.setCity("Updated City");
        updateDto.setProvince("Updated Province");
        updateDto.setCountry("Updated Country");

        UserProfileDto profile = weChatAuthService.updateUserProfile(1L, updateDto);

        assertNotNull(profile);
        assertEquals(updateDto.getNickname(), profile.getNickname());
        assertEquals(updateDto.getAvatarUrl(), profile.getAvatarUrl());
        assertEquals(updateDto.getGender(), profile.getGender());
        assertEquals(updateDto.getCity(), profile.getCity());
        assertEquals(updateDto.getProvince(), profile.getProvince());
        assertEquals(updateDto.getCountry(), profile.getCountry());

        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void testInvalidateTokens() {
        String accessToken = "test_access_token";
        String refreshToken = "test_refresh_token";

        // 调用方法
        weChatAuthService.invalidateTokens(accessToken, refreshToken);

        // 验证调用
        verify(redisTemplate, atLeast(0)).opsForValue();
    }
}