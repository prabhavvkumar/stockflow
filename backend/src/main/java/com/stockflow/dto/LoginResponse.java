package com.stockflow.dto;

public record LoginResponse(String token, long expiresIn, UserResponse user) {
}
