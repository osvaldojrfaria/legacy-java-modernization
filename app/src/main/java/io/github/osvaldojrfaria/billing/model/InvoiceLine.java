package io.github.osvaldojrfaria.billing.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;

@Entity
public class InvoiceLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Invoice invoice;

    private String description;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal taxRate;

    protected InvoiceLine() {}

    InvoiceLine(Invoice invoice, String description, Integer quantity, BigDecimal unitPrice, BigDecimal taxRate) {
        this.invoice = invoice;
        this.description = description;
        this.quantity = quantity;
        this.unitPrice = Money.round(unitPrice);
        this.taxRate = taxRate;
    }

    public String description() {
        return description;
    }

    public Integer quantity() {
        return quantity;
    }

    public BigDecimal unitPrice() {
        return unitPrice;
    }

    public BigDecimal taxRate() {
        return taxRate;
    }

    public BigDecimal total() {
        return Money.round(unitPrice.multiply(BigDecimal.valueOf(quantity)));
    }

    BigDecimal tax() {
        return Money.round(total().multiply(taxRate).movePointLeft(2));
    }
}
