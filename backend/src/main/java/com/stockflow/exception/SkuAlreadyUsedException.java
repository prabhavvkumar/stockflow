package com.stockflow.exception;

import org.springframework.http.HttpStatus;

public class SkuAlreadyUsedException extends ApiException {

    public SkuAlreadyUsedException() {
        super(HttpStatus.CONFLICT, "SKU_ALREADY_USED", "Another product already has this SKU");
    }
}
