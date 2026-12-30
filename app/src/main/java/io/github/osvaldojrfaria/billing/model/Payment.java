package io.github.osvaldojrfaria.billing.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.LocalDate;

@Entity
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Invoice invoice;

    private LocalDate paidOn;
    private Double amount;

    protected Payment() {}

    Payment(Invoice invoice, LocalDate paidOn, Double amount) {
        this.invoice = invoice;
        this.paidOn = paidOn;
        this.amount = amount;
    }

    public LocalDate paidOn() {
        return paidOn;
    }

    public Double amount() {
        return amount;
    }
}
