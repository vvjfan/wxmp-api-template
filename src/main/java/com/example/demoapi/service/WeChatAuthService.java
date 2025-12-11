package com.example.demoapi.service;

import com.example.demoapi.dto.UserProfileDto;
import com.example.demoapi.dto.UserUpdateDto;
import com.example.demoapi.model.User;
import com.example.demoapi.repository.UserRepository;
import com.example.demoapi.util.WeChatUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import java.security.Key;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class WeChatAuthService {
    
    private final UserRepository userRepository;
    private final RedisTemplate<String, String> redisTemplate;
    
    @Value("${wechat.miniprogram.appid}")
    private String appid;
    
    @Value("${wechat.miniprogram.secret}")
    private String secret;
    
    @Value("${jwt.secret}")
    private String jwtSecret;
    
    @Value("${jwt.expiration}")
    private Long jwtExpiration;
    
    private final WebClient webClient = WebClient.builder().build();
    
    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes());
    }
    
    /**
     * 微信小程序登录
     * @param code 小程序登录时获取的code
     * @return token
     */
    public Mono<Map<String, String>> login(String code) {
        // 调用微信接口获取openid和session_key
        String url = "https://api.weixin.qq.com/sns/jscode2session?" +
                "appid=" + appid +
                "&secret=" + secret +
                "&js_code=" + code +
                "&grant_type=authorization_code";
        
        return webClient.get()
                .uri(url)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> {
                    log.error("调用微信接口失败，状态码: {}", response.statusCode());
                    return Mono.error(new RuntimeException("调用微信接口失败"));
                })
                .bodyToMono(Map.class)
                .flatMap(response -> {
                    if (response.containsKey("errcode")) {
                        log.error("微信登录错误，错误码: {}，错误信息: {}", 
                                response.get("errcode"), response.get("errmsg"));
                        return Mono.error(new RuntimeException("微信登录失败"));
                    }
                    
                    String openid = (String) response.get("openid");
                    String sessionKey = (String) response.get("session_key");
                    
                    // 查询用户是否存在
                    Optional<User> optionalUser = userRepository.findByOpenid(openid);
                    User user;
                    if (optionalUser.isPresent()) {
                        // 用户存在，更新session_key
                        user = optionalUser.get();
                        user.setSessionKey(sessionKey);
                        user.setUpdatedAt(LocalDateTime.now());
                    } else {
                        // 用户不存在，创建新用户
                        user = new User();
                        user.setOpenid(openid);
                        user.setSessionKey(sessionKey);
                        user.setCreatedAt(LocalDateTime.now());
                        user.setUpdatedAt(LocalDateTime.now());
                    }
                    
                    // 保存用户信息
                    userRepository.save(user);
                    
                    // 生成JWT tokens
                    Map<String, String> tokens = generateTokens(user.getId());
                    return Mono.just(tokens);
                });
    }
    
    /**
     * 生成JWT tokens (access token 和 refresh token)
     * @param userId 用户ID
     * @return tokens
     */
    Map<String, String> generateTokens(Long userId) {
        Key key = getSigningKey();
        Date now = new Date();
        Date accessTokenExpiration = new Date(now.getTime() + jwtExpiration); // 24小时
        Date refreshTokenExpiration = new Date(now.getTime() + jwtExpiration * 30); // 30天
        
        // 生成 Access Token
        String accessToken = Jwts.builder()
                .setSubject(userId.toString())
                .setIssuedAt(now)
                .setExpiration(accessTokenExpiration)
                .signWith(key, SignatureAlgorithm.HS512)
                .compact();
        
        // 生成 Refresh Token
        String refreshToken = Jwts.builder()
                .setSubject(userId.toString())
                .setIssuedAt(now)
                .setExpiration(refreshTokenExpiration)
                .signWith(key, SignatureAlgorithm.HS512)
                .compact();
        
        // 将refresh token存入Redis，用于后续的注销操作
        String refreshTokenKey = "refresh_token:" + refreshToken;
        redisTemplate.opsForValue().set(refreshTokenKey, userId.toString(), 
                Duration.ofMillis(refreshTokenExpiration.getTime() - now.getTime()));
        
        Map<String, String> tokens = new HashMap<>();
        tokens.put("access_token", accessToken);
        tokens.put("refresh_token", refreshToken);
        return tokens;
    }
    
    /**
     * 刷新token
     * @param refreshToken 刷新token
     * @return 新的tokens
     */
    public Map<String, String> refreshTokens(String refreshToken) {
        try {
            // 检查refresh token是否在黑名单中
            String blacklistKey = "blacklist:" + refreshToken;
            if (Boolean.TRUE.equals(redisTemplate.hasKey(blacklistKey))) {
                throw new RuntimeException("refresh token 已失效");
            }
            
            Key key = getSigningKey();
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(refreshToken)
                    .getBody();
            
            // 检查refresh token是否存在于Redis中
            String refreshTokenKey = "refresh_token:" + refreshToken;
            String userId = redisTemplate.opsForValue().get(refreshTokenKey);
            if (userId == null) {
                throw new RuntimeException("无效的refresh token");
            }
            
            // 从Redis中删除旧的refresh token
            redisTemplate.delete(refreshTokenKey);
            
            // 加入黑名单，防止继续使用
            String blacklistOldKey = "blacklist:" + refreshToken;
            long ttl = claims.getExpiration().getTime() - System.currentTimeMillis();
            if (ttl > 0) {
                redisTemplate.opsForValue().set(blacklistOldKey, "1", Duration.ofMillis(ttl));
            }
            
            // 生成新的tokens
            return generateTokens(Long.valueOf(userId));
        } catch (Exception e) {
            throw new RuntimeException("无效的refresh token");
        }
    }
    
    /**
     * 验证token
     * @param token JWT token
     * @return 用户ID
     */
    public Long validateToken(String token) {
        try {
            // 检查token是否在黑名单中
            String blacklistKey = "blacklist:" + token;
            if (Boolean.TRUE.equals(redisTemplate.hasKey(blacklistKey))) {
                throw new RuntimeException("token 已失效");
            }
            
            Key key = getSigningKey();
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            
            return Long.valueOf(claims.getSubject());
        } catch (Exception e) {
            throw new RuntimeException("无效的token");
        }
    }
    
    /**
     * 注销用户的token
     * @param accessToken 访问token
     * @param refreshToken 刷新token
     */
    public void invalidateTokens(String accessToken, String refreshToken) {
        // 获取token的过期时间
        try {
            Claims accessClaims = Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(accessToken)
                    .getBody();
            
            Claims refreshClaims = Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(refreshToken)
                    .getBody();
            
            // 将token加入黑名单
            long accessTtl = accessClaims.getExpiration().getTime() - System.currentTimeMillis();
            if (accessTtl > 0) {
                String accessBlacklistKey = "blacklist:" + accessToken;
                redisTemplate.opsForValue().set(accessBlacklistKey, "1", Duration.ofMillis(accessTtl));
            }
            
            long refreshTtl = refreshClaims.getExpiration().getTime() - System.currentTimeMillis();
            if (refreshTtl > 0) {
                String refreshBlacklistKey = "blacklist:" + refreshToken;
                redisTemplate.opsForValue().set(refreshBlacklistKey, "1", Duration.ofMillis(refreshTtl));
            }
            
            // 删除refresh token记录
            String refreshTokenKey = "refresh_token:" + refreshToken;
            redisTemplate.delete(refreshTokenKey);
        } catch (Exception e) {
            log.warn("令牌注销过程中发生错误: {}", e.getMessage());
        }
    }
    
    /**
     * 单独注销访问token
     * @param accessToken 访问token
     */
    public void invalidateAccessToken(String accessToken) {
        try {
            Claims accessClaims = Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(accessToken)
                    .getBody();
            
            long accessTtl = accessClaims.getExpiration().getTime() - System.currentTimeMillis();
            if (accessTtl > 0) {
                String accessBlacklistKey = "blacklist:" + accessToken;
                redisTemplate.opsForValue().set(accessBlacklistKey, "1", Duration.ofMillis(accessTtl));
            }
        } catch (Exception e) {
            log.warn("访问令牌注销过程中发生错误: {}", e.getMessage());
        }
    }
    
    /**
     * 单独注销刷新token
     * @param refreshToken 刷新token
     */
    public void invalidateRefreshToken(String refreshToken) {
        try {
            Claims refreshClaims = Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(refreshToken)
                    .getBody();
            
            long refreshTtl = refreshClaims.getExpiration().getTime() - System.currentTimeMillis();
            if (refreshTtl > 0) {
                String refreshBlacklistKey = "blacklist:" + refreshToken;
                redisTemplate.opsForValue().set(refreshBlacklistKey, "1", Duration.ofMillis(refreshTtl));
            }
            
            // 删除refresh token记录
            String refreshTokenKey = "refresh_token:" + refreshToken;
            redisTemplate.delete(refreshTokenKey);
        } catch (Exception e) {
            log.warn("刷新令牌注销过程中发生错误: {}", e.getMessage());
        }
    }
    
    /**
     * 获取用户资料
     * @param userId 用户ID
     * @return 用户资料
     */
    @Cacheable(value = "userProfile", key = "#userId")
    public UserProfileDto getUserProfile(Long userId) {
        Optional<User> optionalUser = userRepository.findById(userId);
        if (optionalUser.isEmpty()) {
            throw new RuntimeException("用户不存在");
        }
        
        User user = optionalUser.get();
        UserProfileDto profileDto = new UserProfileDto();
        profileDto.setId(user.getId());
        profileDto.setOpenid(user.getOpenid());
        profileDto.setNickname(user.getNickname());
        profileDto.setAvatarUrl(user.getAvatarUrl());
        profileDto.setGender(user.getGender());
        profileDto.setCity(user.getCity());
        profileDto.setProvince(user.getProvince());
        profileDto.setCountry(user.getCountry());
        profileDto.setCreatedAt(user.getCreatedAt());
        profileDto.setUpdatedAt(user.getUpdatedAt());
        
        return profileDto;
    }
    
    /**
     * 更新用户资料
     * @param userId 用户ID
     * @param updateDto 更新资料
     * @return 更新后的用户资料
     */
    @CacheEvict(value = "userProfile", key = "#userId")
    public UserProfileDto updateUserProfile(Long userId, UserUpdateDto updateDto) {
        Optional<User> optionalUser = userRepository.findById(userId);
        if (optionalUser.isEmpty()) {
            throw new RuntimeException("用户不存在");
        }
        
        User user = optionalUser.get();
        user.setNickname(updateDto.getNickname());
        user.setAvatarUrl(updateDto.getAvatarUrl());
        user.setGender(updateDto.getGender());
        user.setCity(updateDto.getCity());
        user.setProvince(updateDto.getProvince());
        user.setCountry(updateDto.getCountry());
        user.setUpdatedAt(LocalDateTime.now());
        
        userRepository.save(user);
        
        UserProfileDto profileDto = new UserProfileDto();
        profileDto.setId(user.getId());
        profileDto.setOpenid(user.getOpenid());
        profileDto.setNickname(user.getNickname());
        profileDto.setAvatarUrl(user.getAvatarUrl());
        profileDto.setGender(user.getGender());
        profileDto.setCity(user.getCity());
        profileDto.setProvince(user.getProvince());
        profileDto.setCountry(user.getCountry());
        profileDto.setCreatedAt(user.getCreatedAt());
        profileDto.setUpdatedAt(user.getUpdatedAt());
        
        return profileDto;
    }
    
    /**
     * 解密微信加密数据
     * @param userId 用户ID
     * @param encryptedData 加密数据
     * @param iv 加密初始向量
     * @return 解密后的数据
     */
    public String decryptWeChatData(Long userId, String encryptedData, String iv) {
        Optional<User> optionalUser = userRepository.findById(userId);
        if (optionalUser.isEmpty()) {
            throw new RuntimeException("用户不存在");
        }
        
        User user = optionalUser.get();
        String sessionKey = user.getSessionKey();
        
        if (sessionKey == null || sessionKey.isEmpty()) {
            throw new RuntimeException("用户session key不存在");
        }
        
        return WeChatUtil.decrypt(encryptedData, sessionKey, iv);
    }
}