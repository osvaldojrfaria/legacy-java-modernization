package io.github.osvaldojrfaria.billing.dto;

import io.github.osvaldojrfaria.billing.model.Invoice;
import io.github.osvaldojrfaria.billing.model.InvoiceLine;
import io.github.osvaldojrfaria.billing.model.Money;
import io.github.osvaldojrfaria.billing.model.Payment;
import java.time.LocalDate;
import java.util.List;

/** Clients have always received every field: what does not apply is null, not absent. */
public record InvoiceView(
        Long id,
        String number,
        Long customerId,
        String customerName,
        String currency,
        LocalDate issueDate,
        LocalDate dueDate,
        Invoice.Status status,
        Double net,
        Double tax,
        Double total,
        Double exchangeRate,
        Double totalUsd,
        Double paid,
        Double balance,
        List<LineView> lines,
        List<PaymentView> payments) {

    public record LineView(String description, Integer quantity, Double unitPrice, Double taxRate, Double total) {

        static LineView of(InvoiceLine line) {
            return new LineView(line.description(), line.quantity(), line.unitPrice(), line.taxRate(), line.total());
        }
    }

    public record PaymentView(LocalDate paidOn, Double amount) {

        static PaymentView of(Payment payment) {
            return new PaymentView(payment.paidOn(), payment.amount());
        }
    }

    public static InvoiceView of(Invoice invoice) {
        return view(
                invoice,
                invoice.getLines().stream().map(LineView::of).toList(),
                invoice.getPayments().stream().map(PaymentView::of).toList());
    }

    /** Without lines and payments. */
    public static InvoiceView summaryOf(Invoice invoice) {
        return view(invoice, null, null);
    }

    private static InvoiceView view(Invoice invoice, List<LineView> lines, List<PaymentView> payments) {
        return new InvoiceView(
                invoice.getId(),
                invoice.getNumber(),
                invoice.getCustomer().getId(),
                invoice.getCustomer().getName(),
                invoice.getCurrency(),
                invoice.getIssueDate(),
                invoice.getDueDate(),
                invoice.getStatus(),
                invoice.getNet(),
                invoice.getTax(),
                invoice.getTotal(),
                invoice.getExchangeRate(),
                invoice.getTotalUsd(),
                invoice.paid(),
                invoice.balance(),
                lines,
                payments);
    }

    /** Only the total, in another currency. */
    public InvoiceView in(String other, Double rate) {
        return new InvoiceView(
                id, number, customerId, customerName, other, issueDate, dueDate, status,
                null, null, Money.round(totalUsd / rate), rate, totalUsd, null, null, null, null);
    }
}
