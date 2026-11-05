package com.vetassist.dto;
import com.vetassist.entity.UserRole;
public record AuthResponse(String accessToken,String refreshToken,long expiresIn,UserInfo user) {
 public record UserInfo(Long id,String fullName,String email,String phone,UserRole role) {}
}
