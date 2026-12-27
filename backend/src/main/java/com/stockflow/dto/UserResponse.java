package com.stockflow.dto;

import com.stockflow.entity.Role;
import com.stockflow.entity.User;

public record UserResponse(Long id, String fullName, String email, Role role, boolean active) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(), user.getFullName(), user.getEmail(), user.getRole(), user.isActive());
    }
}
