package com.stockflow.exception;

import org.springframework.http.HttpStatus;

public class ReceiptExceedsOrderException extends ApiException {

    public ReceiptExceedsOrderException(String product, int outstanding) {
        super(HttpStatus.CONFLICT, "RECEIPT_EXCEEDS_ORDER", "Only " + outstanding + " units of " + product + " are still outstanding");
    }
}
