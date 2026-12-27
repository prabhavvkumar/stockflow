package com.stockflow.entity;

public enum OrderStatus {
    DRAFT,
    PLACED,
    PARTIALLY_RECEIVED,
    RECEIVED,
    CANCELLED;

    public boolean canChangeTo(OrderStatus next) {
        return switch (this) {
            case DRAFT -> next == PLACED || next == CANCELLED;
            case PLACED -> next == PARTIALLY_RECEIVED || next == RECEIVED || next == CANCELLED;
            case PARTIALLY_RECEIVED -> next == PARTIALLY_RECEIVED || next == RECEIVED;
            case RECEIVED, CANCELLED -> false;
        };
    }
}
