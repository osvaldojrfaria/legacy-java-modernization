package io.github.osvaldojrfaria.billing.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** An invoice and its rules: what it adds up to, when it can be paid and when it can be cancelled. */
@Entity
public class Invoice {

    public enum Status {
        OPEN,
        PAID,
        CANCELLED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String number;

    @ManyToOne
    private Customer customer;

    private String currency;
    private LocalDate issueDate;
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    private Status status = Status.OPEN;

    private Double net = 0.0;
    private Double tax = 0.0;
    private Double total = 0.0;
    private Double exchangeRate;
    private Double totalUsd = 0.0;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<InvoiceLine> lines = new ArrayList<>();

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<Payment> payments = new ArrayList<>();

    protected Invoice() {}

    public Invoice(
            String number, Customer customer, String currency, Double exchangeRate, LocalDate issueDate, LocalDate dueDate) {
        this.number = number;
        this.customer = customer;
        this.currency = currency;
        this.exchangeRate = exchangeRate;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
    }

    public void add(String description, Integer quantity, Double unitPrice, Double taxRate) {
        var line = new InvoiceLine(this, description, quantity, unitPrice, taxRate);
        lines.add(line);
        net = Money.round(net + line.total());
        tax = Money.round(tax + line.tax());
        total = Money.round(net + tax);
        totalUsd = Money.round(total * exchangeRate);
    }

    public void pay(LocalDate paidOn, Double amount) {
        requireOpen();
        if (amount <= 0 || amount > balance())
            throw new IllegalArgumentException("Amount must be between 0.01 and " + balance());
        payments.add(new Payment(this, paidOn, amount));
        if (paid() == total) status = Status.PAID;
    }

    public void cancel() {
        requireOpen();
        if (!payments.isEmpty()) throw new IllegalStateException("Invoice has payments");
        status = Status.CANCELLED;
    }

    private void requireOpen() {
        if (status != Status.OPEN) throw new IllegalStateException("Invoice is " + status);
    }

    public Double paid() {
        return Money.round(payments.stream().mapToDouble(Payment::amount).sum());
    }

    public Double balance() {
        return Money.round(total - paid());
    }

    public Long getId() {
        return id;
    }

    public String getNumber() {
        return number;
    }

    public Customer getCustomer() {
        return customer;
    }

    public String getCurrency() {
        return currency;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public Status getStatus() {
        return status;
    }

    public Double getNet() {
        return net;
    }

    public Double getTax() {
        return tax;
    }

    public Double getTotal() {
        return total;
    }

    public Double getExchangeRate() {
        return exchangeRate;
    }

    public Double getTotalUsd() {
        return totalUsd;
    }

    public List<InvoiceLine> getLines() {
        return lines;
    }

    public List<Payment> getPayments() {
        return payments;
    }
}
