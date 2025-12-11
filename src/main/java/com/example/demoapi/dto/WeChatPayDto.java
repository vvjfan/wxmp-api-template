package com.example.demoapi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class WeChatPayDto {
    @NotBlank(message = "订单ID不能为空")
    private String orderId;
    
    @NotBlank(message = "商品描述不能为空")
    private String description;
    
    @NotNull(message = "金额不能为空")
    @Positive(message = "金额必须大于0")
    private Integer amount; // 单位为分
    
    @NotBlank(message = "用户openid不能为空")
    private String openid;
    
    @NotBlank(message = "IP地址不能为空")
    private String ip;
}