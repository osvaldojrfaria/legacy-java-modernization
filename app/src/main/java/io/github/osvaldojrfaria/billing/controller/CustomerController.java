package io.github.osvaldojrfaria.billing.controller;

import io.github.osvaldojrfaria.billing.dto.CustomerDTO;
import io.github.osvaldojrfaria.billing.dto.InvoiceDTO;
import io.github.osvaldojrfaria.billing.service.CustomerService;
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
@RequestMapping("/api/customers")
public class CustomerController {

    @Autowired
    private CustomerService customerService;

    @Autowired
    private InvoiceService invoiceService;

    @RequestMapping(method = RequestMethod.GET)
    public List<CustomerDTO> search(@RequestParam(required = false) String name) {
        return customerService.search(name);
    }

    @RequestMapping(value = "/{id}", method = RequestMethod.GET)
    public CustomerDTO find(@PathVariable Long id) {
        return customerService.find(id);
    }

    @RequestMapping(method = RequestMethod.POST)
    public ResponseEntity<CustomerDTO> create(@Valid @RequestBody CustomerDTO dto) {
        return new ResponseEntity<CustomerDTO>(customerService.create(dto), HttpStatus.CREATED);
    }

    @RequestMapping(value = "/{id}/statement", method = RequestMethod.GET)
    public List<InvoiceDTO> statement(@PathVariable Long id, @RequestParam String from, @RequestParam String to) {
        return invoiceService.statement(id, from, to);
    }
}
