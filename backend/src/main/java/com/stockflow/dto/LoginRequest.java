package com.stockflow.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String email, @NotBlank String password) {

    // The generated version would print the password in logs.
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]";
    }
}
