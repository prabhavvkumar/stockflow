package com.stockflow.exception;

import org.springframework.http.HttpStatus;

public class InsufficientStockException extends ApiException {

    public InsufficientStockException(String product, int available) {
        super(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "Only " + available + " units of " + product + " are in stock");
    }
}
