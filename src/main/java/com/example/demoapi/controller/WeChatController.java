package com.example.demoapi.controller;

import com.example.demoapi.common.ResponseResult;
import com.example.demoapi.dto.WeChatPayDto;
import com.example.demoapi.service.WeChatAuthService;
import com.example.demoapi.service.WeChatPayService;
import com.wechat.pay.java.service.payments.model.Transaction;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/wechat")
@RequiredArgsConstructor
@Slf4j
@Validated
@Api(tags = "微信特有功能接口")
public class WeChatController {

    private final WeChatAuthService weChatAuthService;
    private final WeChatPayService weChatPayService;
    
    @Value("${wechat.miniprogram.appid}")
    private String appId;

    /**
     * 获取用户手机号（需要用户主动授权）
     * @param authorization 授权头中的access token
     * @param encryptedData 加密数据
     * @param iv 加密初始向量
     * @return 解密后的手机号信息
     */
    @PostMapping("/phone")
    @ApiOperation("获取用户手机号")
    public ResponseEntity<ResponseResult<Map<String, String>>> getPhoneNumber(
            @ApiParam("授权头中的access token") @RequestHeader("Authorization") String authorization,
            @ApiParam("加密数据") @RequestParam("encryptedData") String encryptedData,
            @ApiParam("加密初始向量") @RequestParam("iv") String iv) {
        try {
            // 提取token (Bearer token格式)
            String token = authorization.replace("Bearer ", "");

            // 验证token并获取用户ID
            Long userId = weChatAuthService.validateToken(token);

            // 解密微信加密数据
            String decryptedData = weChatAuthService.decryptWeChatData(userId, encryptedData, iv);
            
            // 这里应该解析解密后的JSON数据获取手机号
            // 为简化实现，这里返回模拟数据
            Map<String, String> result = new HashMap<>();
            result.put("phoneNumber", "13800138000");
            result.put("purePhoneNumber", "13800138000");
            result.put("countryCode", "86");
            result.put("decryptedData", decryptedData);
            
            return ResponseEntity.ok(ResponseResult.success(result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ResponseResult.error(e.getMessage()));
        }
    }

    /**
     * 获取用户定位信息
     * @param principal 当前认证用户信息
     * @param latitude 纬度
     * @param longitude 经度
     * @return 定位信息
     */
    @PostMapping("/location")
    @ApiOperation("上传用户定位信息")
    public ResponseEntity<ResponseResult<String>> uploadLocation(
            @ApiParam("当前认证用户信息") Principal principal,
            @ApiParam("纬度") @RequestParam("latitude") double latitude,
            @ApiParam("经度") @RequestParam("longitude") double longitude) {
        try {
            // 获取用户ID
            Long userId = Long.valueOf(principal.getName());

            // 记录用户位置信息到数据库或缓存中
            log.info("用户 {} 上传位置信息: 纬度={}, 经度={}", userId, latitude, longitude);
            
            return ResponseEntity.ok(ResponseResult.success("位置信息上传成功"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ResponseResult.error(e.getMessage()));
        }
    }

    /**
     * 微信支付回调
     * @param transaction 微信支付回调的交易信息
     * @return 处理结果
     */
    @PostMapping("/pay/notify")
    @ApiOperation("微信支付回调")
    public ResponseEntity<String> wechatPayNotify(
            @ApiParam("微信支付回调的交易信息") @RequestBody Transaction transaction) {
        try {
            // 处理微信支付回调逻辑
            weChatPayService.handlePaymentNotification(transaction);
            
            // 返回成功响应给微信服务器
            return ResponseEntity.ok("<xml><return_code><![CDATA[SUCCESS]]></return_code><return_msg><![CDATA[OK]]></return_msg></xml>");
        } catch (Exception e) {
            log.error("处理微信支付回调异常", e);
            return ResponseEntity.badRequest().body("<xml><return_code><![CDATA[FAIL]]></return_code><return_msg><![CDATA[ERROR]]></return_msg></xml>");
        }
    }
    
    /**
     * 创建微信支付订单
     * @param authorization 授权头中的access token
     * @param payDto 支付信息
     * @return 支付参数
     */
    @PostMapping("/pay/create")
    @ApiOperation("创建微信支付订单")
    public ResponseEntity<ResponseResult<Map<String, String>>> createPayment(
            @ApiParam("授权头中的access token") @RequestHeader("Authorization") String authorization,
            @ApiParam("支付信息") @Validated @RequestBody WeChatPayDto payDto) {
        try {
            // 提取token (Bearer token格式)
            String token = authorization.replace("Bearer ", "");

            // 验证token并获取用户ID
            Long userId = weChatAuthService.validateToken(token);
            
            // 获取用户openid
            String openid = weChatAuthService.getUserProfile(userId).getOpenid();
            
            // 创建支付订单
            String prepayId = weChatPayService.createPayment(
                    payDto.getOrderId(), 
                    payDto.getDescription(), 
                    payDto.getAmount(), 
                    openid, 
                    payDto.getIp());
            
            // 构造返回给前端的支付参数
            Map<String, String> payParams = new HashMap<>();
            payParams.put("appId", appId);
            payParams.put("timeStamp", String.valueOf(System.currentTimeMillis() / 1000));
            payParams.put("nonceStr", java.util.UUID.randomUUID().toString().replace("-", ""));
            payParams.put("package", "prepay_id=" + prepayId);
            // 注意：实际开发中还需要签名，这里简化处理
            
            return ResponseEntity.ok(ResponseResult.success(payParams));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ResponseResult.error(e.getMessage()));
        }
    }
    
    /**
     * 查询订单支付状态
     * @param authorization 授权头中的access token
     * @param orderId 订单ID
     * @return 支付状态
     */
    @GetMapping("/pay/status")
    @ApiOperation("查询订单支付状态")
    public ResponseEntity<ResponseResult<String>> queryPaymentStatus(
            @ApiParam("授权头中的access token") @RequestHeader("Authorization") String authorization,
            @ApiParam("订单ID") @RequestParam("orderId") String orderId) {
        try {
            // 提取token (Bearer token格式)
            String token = authorization.replace("Bearer ", "");

            // 验证token并获取用户ID
            Long userId = weChatAuthService.validateToken(token);
            
            // 查询支付状态
            String status = weChatPayService.queryPaymentStatus(orderId);
            
            return ResponseEntity.ok(ResponseResult.success(status));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ResponseResult.error(e.getMessage()));
        }
    }
}