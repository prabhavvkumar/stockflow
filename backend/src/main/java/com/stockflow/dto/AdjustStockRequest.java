package com.stockflow.dto;

import com.stockflow.entity.MovementType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AdjustStockRequest(
        @NotNull MovementType type,
        @NotNull @Positive @Max(100_000) Integer quantity,
        @NotBlank @Size(max = 300) String remarks) {
}
