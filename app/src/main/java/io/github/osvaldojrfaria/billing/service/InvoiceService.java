package io.github.osvaldojrfaria.billing.service;

import static java.util.stream.Collectors.groupingBy;

import io.github.osvaldojrfaria.billing.dto.InvoiceRequest;
import io.github.osvaldojrfaria.billing.dto.InvoiceView;
import io.github.osvaldojrfaria.billing.dto.OverdueView;
import io.github.osvaldojrfaria.billing.dto.PaymentRequest;
import io.github.osvaldojrfaria.billing.model.Invoice;
import io.github.osvaldojrfaria.billing.repository.InvoiceRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class InvoiceService {

    private static final int DAYS_TO_PAY = 30;

    private final InvoiceRepository invoices;
    private final CustomerService customers;
    private final RateService rates;
    private final TransactionTemplate transaction;

    public InvoiceService(InvoiceRepository invoices, CustomerService customers, RateService rates, TransactionTemplate transaction) {
        this.invoices = invoices;
        this.customers = customers;
        this.rates = rates;
        this.transaction = transaction;
    }

    @Transactional(readOnly = true)
    public InvoiceView find(Long id) {
        return InvoiceView.of(load(id));
    }

    /**
     * The same invoice with its total in another currency, at today's rate. Outside a transaction on purpose:
     * waiting for the other system must not hold a database connection.
     */
    public InvoiceView findIn(Long id, String currency) {
        var invoice = transaction.execute(_ -> find(id));
        return invoice.in(currency, rates.toUsd(currency));
    }

    @Transactional(readOnly = true)
    public List<InvoiceView> statement(Long customerId, LocalDate from, LocalDate to) {
        customers.load(customerId);
        return invoices.findByCustomerIdAndIssueDateBetweenOrderByIssueDateAscIdAsc(customerId, from, to).stream()
                .map(InvoiceView::summaryOf)
                .toList();
    }

    /** The exchange rate is asked for before the transaction starts, for the same reason. */
    public InvoiceView create(InvoiceRequest request) {
        customers.load(request.customerId());
        var rate = rates.toUsd(request.currency());
        return transaction.execute(_ -> save(request, rate));
    }

    private InvoiceView save(InvoiceRequest request, BigDecimal rate) {
        invoices.lockNumbers();
        var invoice = new Invoice(
                "INV-%05d".formatted(invoices.count() + 1),
                customers.load(request.customerId()),
                request.currency(),
                rate,
                request.issueDate(),
                Objects.requireNonNullElse(request.dueDate(), request.issueDate().plusDays(DAYS_TO_PAY)));
        for (var line : request.lines())
            invoice.add(line.description(), line.quantity(), line.unitPrice(), line.taxRate());
        return InvoiceView.of(invoices.save(invoice));
    }

    @Transactional
    public InvoiceView pay(Long id, PaymentRequest request) {
        var invoice = loadForUpdate(id);
        invoice.pay(request.paidOn(), request.amount());
        return InvoiceView.of(invoice);
    }

    @Transactional
    public InvoiceView cancel(Long id) {
        var invoice = loadForUpdate(id);
        invoice.cancel();
        return InvoiceView.of(invoice);
    }

    /** What each customer owes past the due date, by age, with a late fee. */
    @Transactional(readOnly = true)
    public List<OverdueView> overdue(LocalDate date) {
        return invoices.findOverdue(date).stream()
                .collect(groupingBy(invoice -> invoice.getCustomer().getId(), TreeMap::new, Overdue.on(date)))
                .values()
                .stream()
                .toList();
    }

    private Invoice load(Long id) {
        return invoices.findById(id).orElseThrow(() -> new NotFoundException("Invoice not found: " + id));
    }

    private Invoice loadForUpdate(Long id) {
        return invoices.findForUpdate(id).orElseThrow(() -> new NotFoundException("Invoice not found: " + id));
    }
}
