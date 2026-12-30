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
import java.math.BigDecimal;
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

    private BigDecimal net = BigDecimal.ZERO;
    private BigDecimal tax = BigDecimal.ZERO;
    private BigDecimal total = BigDecimal.ZERO;
    private BigDecimal exchangeRate;
    private BigDecimal totalUsd = BigDecimal.ZERO;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<InvoiceLine> lines = new ArrayList<>();

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<Payment> payments = new ArrayList<>();

    protected Invoice() {}

    public Invoice(
            String number, Customer customer, String currency, BigDecimal exchangeRate, LocalDate issueDate, LocalDate dueDate) {
        this.number = number;
        this.customer = customer;
        this.currency = currency;
        this.exchangeRate = exchangeRate;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
    }

    public void add(String description, Integer quantity, BigDecimal unitPrice, BigDecimal taxRate) {
        var line = new InvoiceLine(this, description, quantity, unitPrice, taxRate);
        lines.add(line);
        net = net.add(line.total());
        tax = tax.add(line.tax());
        total = net.add(tax);
        totalUsd = Money.round(total.multiply(exchangeRate));
    }

    public void pay(LocalDate paidOn, BigDecimal sent) {
        requireOpen();
        var amount = Money.round(sent);
        if (amount.signum() <= 0 || amount.compareTo(balance()) > 0)
            throw new IllegalArgumentException("Amount must be between 0.01 and " + balance());
        payments.add(new Payment(this, paidOn, amount));
        if (balance().signum() == 0) status = Status.PAID;
    }

    public void cancel() {
        requireOpen();
        if (!payments.isEmpty()) throw new IllegalStateException("Invoice has payments");
        status = Status.CANCELLED;
    }

    private void requireOpen() {
        if (status != Status.OPEN) throw new IllegalStateException("Invoice is " + status);
    }

    public BigDecimal paid() {
        return payments.stream().map(Payment::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal balance() {
        return total.subtract(paid());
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

    public BigDecimal getNet() {
        return net;
    }

    public BigDecimal getTax() {
        return tax;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public BigDecimal getExchangeRate() {
        return exchangeRate;
    }

    public BigDecimal getTotalUsd() {
        return totalUsd;
    }

    public List<InvoiceLine> getLines() {
        return lines;
    }

    public List<Payment> getPayments() {
        return payments;
    }
}
