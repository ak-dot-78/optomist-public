package com.optomist.backend_app.exceptions;

public class MarketDataException extends RuntimeException {
    private final int status;
    private final String retryAfter;

    public MarketDataException(int status, String retryAfter) {
        super("Market data API returned " + status);
        this.status = status;
        this.retryAfter = retryAfter;
    }

    public int getStatus() { return status; }
    public String getRetryAfter() { return retryAfter; }
}
