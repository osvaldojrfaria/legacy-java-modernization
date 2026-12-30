package io.github.osvaldojrfaria.billing.model;

public final class Money {

    private Money() {}

    public static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}
