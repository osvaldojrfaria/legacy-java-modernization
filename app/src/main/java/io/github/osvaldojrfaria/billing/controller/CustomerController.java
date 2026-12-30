package io.github.osvaldojrfaria.billing.controller;

import io.github.osvaldojrfaria.billing.dto.CustomerRequest;
import io.github.osvaldojrfaria.billing.dto.CustomerView;
import io.github.osvaldojrfaria.billing.dto.InvoiceView;
import io.github.osvaldojrfaria.billing.service.CustomerService;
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
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customers;
    private final InvoiceService invoices;

    public CustomerController(CustomerService customers, InvoiceService invoices) {
        this.customers = customers;
        this.invoices = invoices;
    }

    @GetMapping
    public List<CustomerView> search(@RequestParam(required = false) String name) {
        return customers.search(name);
    }

    @GetMapping("/{id}")
    public CustomerView find(@PathVariable Long id) {
        return customers.find(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerView create(@Valid @RequestBody CustomerRequest request) {
        return customers.create(request);
    }

    @GetMapping("/{id}/statement")
    public List<InvoiceView> statement(@PathVariable Long id, @RequestParam LocalDate from, @RequestParam LocalDate to) {
        return invoices.statement(id, from, to);
    }
}
