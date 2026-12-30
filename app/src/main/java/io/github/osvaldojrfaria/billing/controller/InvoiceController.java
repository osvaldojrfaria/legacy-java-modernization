package io.github.osvaldojrfaria.billing.controller;

import io.github.osvaldojrfaria.billing.dto.InvoiceRequest;
import io.github.osvaldojrfaria.billing.dto.InvoiceView;
import io.github.osvaldojrfaria.billing.dto.OverdueView;
import io.github.osvaldojrfaria.billing.dto.PaymentRequest;
import io.github.osvaldojrfaria.billing.service.InvoiceService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class InvoiceController {

    private final InvoiceService invoices;

    public InvoiceController(InvoiceService invoices) {
        this.invoices = invoices;
    }

    @GetMapping("/invoices/{id}")
    public InvoiceView find(@PathVariable Long id, @RequestParam(required = false) String currency) {
        return currency == null ? invoices.find(id) : invoices.findIn(id, currency);
    }

    @PostMapping("/invoices")
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceView create(@Valid @RequestBody InvoiceRequest request) {
        return invoices.create(request);
    }

    @PostMapping("/invoices/{id}/payments")
    public InvoiceView pay(@PathVariable Long id, @Valid @RequestBody PaymentRequest request) {
        return invoices.pay(id, request);
    }

    @PostMapping("/invoices/{id}/cancel")
    public InvoiceView cancel(@PathVariable Long id) {
        return invoices.cancel(id);
    }

    @GetMapping("/reports/overdue")
    public List<OverdueView> overdue(@RequestParam LocalDate date) {
        return invoices.overdue(date);
    }
}
