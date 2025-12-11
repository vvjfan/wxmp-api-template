package com.example.demoapi.controller;

import com.example.demoapi.common.ResponseResult;
import com.example.demoapi.dto.UserProfileDto;
import com.example.demoapi.dto.UserUpdateDto;
import com.example.demoapi.service.WeChatAuthService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Validated
@Api(tags = "用户接口")
public class UserController {
    
    private final WeChatAuthService weChatAuthService;
    
    /**
     * 获取当前用户资料
     * @param authorization 授权头中的access token
     * @return 用户资料
     */
    @GetMapping("/profile")
    @ApiOperation("获取用户资料")
    public ResponseEntity<ResponseResult<UserProfileDto>> getUserProfile(
            @ApiParam("授权头中的access token") @RequestHeader("Authorization") String authorization) {
        try {
            // 提取token (Bearer token格式)
            String token = authorization.replace("Bearer ", "");
            
            // 验证token并获取用户ID
            Long userId = weChatAuthService.validateToken(token);
            
            // 获取用户资料
            UserProfileDto profile = weChatAuthService.getUserProfile(userId);
            
            return ResponseEntity.ok(ResponseResult.success(profile));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ResponseResult.error(e.getMessage()));
        }
    }
    
    /**
     * 更新用户资料
     * @param authorization 授权头中的access token
     * @param updateDto 更新资料
     * @return 更新后的用户资料
     */
    @PutMapping("/profile")
    @ApiOperation("更新用户资料")
    public ResponseEntity<ResponseResult<UserProfileDto>> updateUserProfile(
            @ApiParam("授权头中的access token") @RequestHeader("Authorization") String authorization,
            @ApiParam("更新资料") @Validated @RequestBody UserUpdateDto updateDto) {
        try {
            // 提取token (Bearer token格式)
            String token = authorization.replace("Bearer ", "");
            
            // 验证token并获取用户ID
            Long userId = weChatAuthService.validateToken(token);
            
            // 更新用户资料
            UserProfileDto profile = weChatAuthService.updateUserProfile(userId, updateDto);
            
            return ResponseEntity.ok(ResponseResult.success(profile));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ResponseResult.error(e.getMessage()));
        }
    }
}