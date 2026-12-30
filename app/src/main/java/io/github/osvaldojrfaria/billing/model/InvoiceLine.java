package io.github.osvaldojrfaria.billing.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class InvoiceLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Invoice invoice;

    private String description;
    private Integer quantity;
    private Double unitPrice;
    private Double taxRate;

    protected InvoiceLine() {}

    InvoiceLine(Invoice invoice, String description, Integer quantity, Double unitPrice, Double taxRate) {
        this.invoice = invoice;
        this.description = description;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.taxRate = taxRate;
    }

    public String description() {
        return description;
    }

    public Integer quantity() {
        return quantity;
    }

    public Double unitPrice() {
        return unitPrice;
    }

    public Double taxRate() {
        return taxRate;
    }

    public Double total() {
        return Money.round(quantity * unitPrice);
    }

    Double tax() {
        return Money.round(quantity * unitPrice * taxRate / 100);
    }
}
