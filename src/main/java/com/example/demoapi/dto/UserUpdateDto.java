package com.example.demoapi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserUpdateDto {
    @NotBlank(message = "昵称不能为空")
    @Size(max = 50, message = "昵称长度不能超过50个字符")
    private String nickname;
    
    private String avatarUrl;
    
    private String gender;
    
    @Size(max = 100, message = "城市长度不能超过100个字符")
    private String city;
    
    @Size(max = 100, message = "省份长度不能超过100个字符")
    private String province;
    
    @Size(max = 100, message = "国家长度不能超过100个字符")
    private String country;
}