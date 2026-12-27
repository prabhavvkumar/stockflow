package com.stockflow.exception;

import org.springframework.http.HttpStatus;

public class OwnAccountChangeException extends ApiException {

    public OwnAccountChangeException() {
        super(HttpStatus.CONFLICT, "OWN_ACCOUNT_CHANGE", "You cannot change your own role or active status");
    }
}
