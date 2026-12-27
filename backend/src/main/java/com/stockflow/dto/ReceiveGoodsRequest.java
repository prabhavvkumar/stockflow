package com.stockflow.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

// version is the order version the user was looking at. It stops the same receipt being saved twice.
public record ReceiveGoodsRequest(
        @NotNull Long version,
        @NotEmpty List<@NotNull @Valid Line> items) {

    public record Line(@NotNull Long itemId, @NotNull @Positive Integer quantity) {
    }
}
