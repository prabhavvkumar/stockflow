package com.stockflow.exception;

import org.springframework.http.HttpStatus;

public class OrderChangedException extends ApiException {

    public OrderChangedException() {
        super(HttpStatus.CONFLICT, "ORDER_CHANGED", "This order has changed since you opened it. Reload it and try again");
    }
}
