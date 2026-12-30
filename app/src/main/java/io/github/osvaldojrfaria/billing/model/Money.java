package io.github.osvaldojrfaria.billing.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Money {

    private Money() {}

    /** To the cent; half a cent goes up. */
    public static BigDecimal round(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal divide(BigDecimal value, BigDecimal by) {
        return value.divide(by, 2, RoundingMode.HALF_UP);
    }
}
