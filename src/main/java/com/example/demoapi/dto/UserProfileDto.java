package com.example.demoapi.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserProfileDto {
    private Long id;
    private String openid;
    private String nickname;
    private String avatarUrl;
    private String gender;
    private String city;
    private String province;
    private String country;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}