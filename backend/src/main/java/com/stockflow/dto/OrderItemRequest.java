package com.stockflow.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record OrderItemRequest(
        @NotNull Long productId,
        @NotNull @Positive @Max(100_000) Integer quantity,
        @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal unitPrice) {
}
