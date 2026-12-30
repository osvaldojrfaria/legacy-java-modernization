package io.github.osvaldojrfaria.billing.service;

public class RatesUnavailableException extends RuntimeException {

    public RatesUnavailableException(Throwable cause) {
        super("Exchange rates are not available now", cause);
    }
}
