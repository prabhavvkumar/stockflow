package com.stockflow.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank @Size(max = 50) String sku,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 1000) String description,
        @NotBlank @Size(max = 50) String category,
        @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal purchasePrice,
        @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal sellingPrice,
        @NotNull @PositiveOrZero Integer reorderLevel) {
}
