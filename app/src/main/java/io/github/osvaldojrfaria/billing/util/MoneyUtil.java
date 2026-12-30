package io.github.osvaldojrfaria.billing.util;

public class MoneyUtil {

    public static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}
