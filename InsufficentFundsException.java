package com.optomist.backend_app.exceptions;

import java.math.BigDecimal;
import org.springframework.http.HttpStatus;

public class InsufficentFundsException extends RuntimeException{
    private final HttpStatus errorCode = HttpStatus.FORBIDDEN;
    private final BigDecimal shortAmount;

    public InsufficentFundsException(String message, BigDecimal amount) {
        super(message);
        this.shortAmount = amount;
    }

    public HttpStatus getErrorCode() {
        return this.errorCode;
    }

    public BigDecimal getShortAmount() {
        return this.shortAmount;
    }

    public String error() {
        return "Insufficent funds, short " + shortAmount + " dollars from purchase";
    }
}
