package com.stockflow.dto;

import com.stockflow.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Email @Size(max = 255) String email,
        // BCrypt accepts at most 72 bytes. These characters take one byte each.
        @NotNull
        @Size(min = 8, max = 72)
        @Pattern(regexp = "[\\x21-\\x7E]*", message = "must use only English letters, digits and symbols, without spaces")
        String password,
        @NotNull Role role) {

    // The generated version would print the password in logs.
    @Override
    public String toString() {
        return "CreateUserRequest[email=" + email + ", role=" + role + "]";
    }
}
