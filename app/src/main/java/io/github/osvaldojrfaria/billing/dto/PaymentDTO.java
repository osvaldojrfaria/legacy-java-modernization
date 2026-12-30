package io.github.osvaldojrfaria.billing.dto;

import java.util.Date;
import jakarta.validation.constraints.NotNull;

public class PaymentDTO {

    @NotNull
    private Date paidOn;
    @NotNull
    private Double amount;

    public Date getPaidOn() {
        return paidOn;
    }

    public void setPaidOn(Date paidOn) {
        this.paidOn = paidOn;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }
}
