package io.github.osvaldojrfaria.billing.controller;

import io.github.osvaldojrfaria.billing.dto.InvoiceDTO;
import io.github.osvaldojrfaria.billing.dto.OverdueDTO;
import io.github.osvaldojrfaria.billing.dto.PaymentDTO;
import io.github.osvaldojrfaria.billing.service.InvoiceService;
import java.util.List;
import javax.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class InvoiceController {

    @Autowired
    private InvoiceService invoiceService;

    @RequestMapping(value = "/invoices/{id}", method = RequestMethod.GET)
    public InvoiceDTO find(@PathVariable Long id, @RequestParam(required = false) String currency) {
        return currency == null ? invoiceService.find(id) : invoiceService.findIn(id, currency);
    }

    @RequestMapping(value = "/invoices", method = RequestMethod.POST)
    public ResponseEntity<InvoiceDTO> create(@Valid @RequestBody InvoiceDTO dto) {
        return new ResponseEntity<InvoiceDTO>(invoiceService.create(dto), HttpStatus.CREATED);
    }

    @RequestMapping(value = "/invoices/{id}/payments", method = RequestMethod.POST)
    public InvoiceDTO pay(@PathVariable Long id, @Valid @RequestBody PaymentDTO dto) {
        return invoiceService.pay(id, dto);
    }

    @RequestMapping(value = "/invoices/{id}/cancel", method = RequestMethod.POST)
    public InvoiceDTO cancel(@PathVariable Long id) {
        return invoiceService.cancel(id);
    }

    @RequestMapping(value = "/reports/overdue", method = RequestMethod.GET)
    public List<OverdueDTO> overdue(@RequestParam String date) {
        return invoiceService.overdue(date);
    }
}
