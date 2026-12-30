package io.github.osvaldojrfaria.billing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.osvaldojrfaria.billing.util.DateUtil;
import org.junit.jupiter.api.Test;

public class DateUtilTest {

    @Test
    public void addsDays() {
        assertEquals(DateUtil.parse("2026-03-02"), DateUtil.addDays(DateUtil.parse("2026-02-28"), 2));
    }

    @Test
    public void countsDays() {
        assertEquals(30, DateUtil.daysBetween(DateUtil.parse("2026-06-01"), DateUtil.parse("2026-07-01")));
    }

    @Test
    public void refusesText() {
        assertThrows(IllegalArgumentException.class, () ->
            DateUtil.parse("tomorrow"));
    }
}
