package com.stockflow.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

// There is no total here: the server calculates it.
public record PurchaseOrderRequest(
        @NotNull Long supplierId,
        @FutureOrPresent LocalDate expectedDeliveryDate,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid OrderItemRequest> items) {
}
