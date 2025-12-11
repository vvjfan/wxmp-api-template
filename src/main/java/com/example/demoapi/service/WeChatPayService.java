package com.example.demoapi.service;

import com.example.demoapi.model.Payment;
import com.example.demoapi.repository.PaymentRepository;
import com.wechat.pay.java.core.Config;
import com.wechat.pay.java.service.payments.jsapi.JsapiService;
import com.wechat.pay.java.service.payments.jsapi.model.*;
import com.wechat.pay.java.service.payments.model.Transaction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class WeChatPayService {
    
    private final Config wechatPayConfig;
    private final PaymentRepository paymentRepository;
    
    @Value("${wechat.pay.mchid}")
    private String merchantId;
    
    @Value("${wechat.miniprogram.appid}")
    private String appId;
    
    @Value("${wechat.pay.notifyUrl}")
    private String notifyUrl;
    
    /**
     * 创建微信支付订单
     * @param orderId 订单ID
     * @param description 商品描述
     * @param amount 金额（单位为分）
     * @param openid 用户openid
     * @param ip 用户IP地址
     * @return 预支付交易会话标识
     */
    public String createPayment(String orderId, String description, Integer amount, String openid, String ip) {
        // 检查订单是否已存在
        Optional<Payment> existingPayment = paymentRepository.findByOrderId(orderId);
        if (existingPayment.isPresent()) {
            throw new RuntimeException("订单已存在");
        }
        
        // 创建本地支付记录
        Payment payment = new Payment();
        payment.setOrderId(orderId);
        payment.setAmount(new BigDecimal(amount).divide(new BigDecimal(100))); // 转换为元
        payment.setCurrency("CNY");
        payment.setStatus("PENDING");
        payment.setDescription(description);
        payment.setCreatedAt(LocalDateTime.now());
        payment.setUpdatedAt(LocalDateTime.now());
        paymentRepository.save(payment);
        
        // 调用微信支付接口
        JsapiService jsapiService = new JsapiService.Builder().config(wechatPayConfig).build();
        
        PrepayRequest request = new PrepayRequest();
        request.setAppid(appId);
        request.setMchid(merchantId);
        request.setDescription(description);
        request.setOutTradeNo(orderId);
        request.setNotifyUrl(notifyUrl);
        
        Amount amountInfo = new Amount();
        amountInfo.setTotal(amount);
        amountInfo.setCurrency("CNY");
        request.setAmount(amountInfo);
        
        Payer payer = new Payer();
        payer.setOpenid(openid);
        request.setPayer(payer);
        
        try {
            PrepayResponse response = jsapiService.prepay(request);
            return response.getPrepayId();
        } catch (Exception e) {
            log.error("创建微信支付订单失败", e);
            payment.setStatus("FAILED");
            payment.setUpdatedAt(LocalDateTime.now());
            paymentRepository.save(payment);
            throw new RuntimeException("创建微信支付订单失败: " + e.getMessage());
        }
    }
    
    /**
     * 处理微信支付回调
     * @param transaction 微信支付回调交易信息
     */
    public void handlePaymentNotification(Transaction transaction) {
        try {
            String orderId = transaction.getOutTradeNo();
            String transactionId = transaction.getTransactionId();
            String status = transaction.getTradeState().toString();
            
            Optional<Payment> optionalPayment = paymentRepository.findByOrderId(orderId);
            if (optionalPayment.isEmpty()) {
                log.warn("支付订单不存在: {}", orderId);
                return;
            }
            
            Payment payment = optionalPayment.get();
            payment.setTransactionId(transactionId);
            payment.setStatus(status);
            payment.setUpdatedAt(LocalDateTime.now());
            paymentRepository.save(payment);
            
            log.info("支付状态更新成功: orderId={}, status={}", orderId, status);
        } catch (Exception e) {
            log.error("处理支付回调失败", e);
            throw new RuntimeException("处理支付回调失败: " + e.getMessage());
        }
    }
    
    /**
     * 查询订单支付状态
     * @param orderId 订单ID
     * @return 订单支付状态
     */
    public String queryPaymentStatus(String orderId) {
        try {
            JsapiService jsapiService = new JsapiService.Builder().config(wechatPayConfig).build();
            QueryOrderByOutTradeNoRequest request = new QueryOrderByOutTradeNoRequest();
            request.setMchid(merchantId);
            request.setOutTradeNo(orderId);
            Transaction transaction = jsapiService.queryOrderByOutTradeNo(request);
            return transaction.getTradeState().toString();
        } catch (Exception e) {
            log.error("查询支付状态失败", e);
            throw new RuntimeException("查询支付状态失败: " + e.getMessage());
        }
    }
    
    /**
     * 关闭订单
     * @param orderId 订单ID
     */
    public void closePayment(String orderId) {
        try {
            JsapiService jsapiService = new JsapiService.Builder().config(wechatPayConfig).build();
            CloseOrderRequest request = new CloseOrderRequest();
            request.setMchid(merchantId);
            request.setOutTradeNo(orderId);
            jsapiService.closeOrder(request);
            
            // 更新本地订单状态
            Optional<Payment> optionalPayment = paymentRepository.findByOrderId(orderId);
            if (optionalPayment.isPresent()) {
                Payment payment = optionalPayment.get();
                payment.setStatus("CLOSED");
                payment.setUpdatedAt(LocalDateTime.now());
                paymentRepository.save(payment);
            }
        } catch (Exception e) {
            log.error("关闭订单失败", e);
            throw new RuntimeException("关闭订单失败: " + e.getMessage());
        }
    }
}