package com.stockflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SupplierRequest(
        @NotBlank @Size(max = 150) String name,
        @Email @Size(max = 255) String email,
        @Pattern(regexp = "[0-9+() -]*", message = "must contain only digits, spaces and + ( ) -")
        @Size(max = 20) String phone,
        @Size(max = 500) String address) {
}
