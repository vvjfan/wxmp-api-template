package com.example.demoapi.controller;

import com.example.demoapi.common.ResponseResult;
import com.example.demoapi.service.WeChatAuthService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Api(tags = "认证接口")
public class AuthController {
    
    private final WeChatAuthService weChatAuthService;
    
    /**
     * 微信小程序登录接口
     * @param code 小程序登录时获取的code
     * @return tokens
     */
    @PostMapping("/login")
    @ApiOperation("微信小程序登录")
    public Mono<ResponseEntity<ResponseResult<Map<String, String>>>> login(
            @ApiParam("小程序登录时获取的code") @RequestParam("code") String code) {
        return weChatAuthService.login(code)
                .map(tokens -> ResponseEntity.ok(ResponseResult.success(tokens)))
                .onErrorReturn(ResponseEntity.badRequest().body(ResponseResult.error("登录失败")));
    }
    
    /**
     * 刷新token接口
     * @param refreshToken 刷新token
     * @return 新的tokens
     */
    @PostMapping("/refresh")
    @ApiOperation("刷新token")
    public ResponseEntity<ResponseResult<Map<String, String>>> refresh(
            @ApiParam("刷新token") @RequestParam("refresh_token") String refreshToken) {
        try {
            Map<String, String> tokens = weChatAuthService.refreshTokens(refreshToken);
            return ResponseEntity.ok(ResponseResult.success(tokens));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ResponseResult.error(e.getMessage()));
        }
    }
    
    /**
     * 注销接口
     * @param principal 当前认证用户信息
     * @param accessToken 访问token
     * @param refreshToken 刷新token
     * @return 注销结果
     */
    @PostMapping("/logout")
    @ApiOperation("注销登录")
    public ResponseEntity<ResponseResult<Void>> logout(
            @ApiParam("当前认证用户信息") Principal principal,
            @ApiParam("访问token") @RequestParam("access_token") String accessToken,
            @ApiParam("刷新token") @RequestParam("refresh_token") String refreshToken) {
        try {
            weChatAuthService.invalidateTokens(accessToken, refreshToken);
            return ResponseEntity.ok(ResponseResult.success("注销成功", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ResponseResult.error(e.getMessage()));
        }
    }
}