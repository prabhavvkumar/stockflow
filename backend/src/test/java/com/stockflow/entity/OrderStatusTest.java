package com.stockflow.entity;

import static com.stockflow.entity.OrderStatus.CANCELLED;
import static com.stockflow.entity.OrderStatus.DRAFT;
import static com.stockflow.entity.OrderStatus.PARTIALLY_RECEIVED;
import static com.stockflow.entity.OrderStatus.PLACED;
import static com.stockflow.entity.OrderStatus.RECEIVED;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OrderStatusTest {

    private static final Map<OrderStatus, List<OrderStatus>> ALLOWED = Map.of(
            DRAFT, List.of(PLACED, CANCELLED),
            PLACED, List.of(PARTIALLY_RECEIVED, RECEIVED, CANCELLED),
            PARTIALLY_RECEIVED, List.of(PARTIALLY_RECEIVED, RECEIVED),
            RECEIVED, List.of(),
            CANCELLED, List.of());

    @Test
    void allowsOnlyThePlannedChanges() {
        ALLOWED.forEach((from, expected) -> assertThat(Arrays.stream(OrderStatus.values()).filter(from::canChangeTo))
                .as("changes from " + from)
                .containsExactlyElementsOf(expected));
    }
}
