package io.github.osvaldojrfaria.billing.service;

import io.github.osvaldojrfaria.billing.dto.CustomerRequest;
import io.github.osvaldojrfaria.billing.dto.CustomerView;
import io.github.osvaldojrfaria.billing.model.Customer;
import io.github.osvaldojrfaria.billing.repository.CustomerRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CustomerService {

    private final CustomerRepository customers;

    public CustomerService(CustomerRepository customers) {
        this.customers = customers;
    }

    public List<CustomerView> search(String name) {
        return customers.search(name == null ? "" : name).stream().map(CustomerView::of).toList();
    }

    public CustomerView find(Long id) {
        return CustomerView.of(load(id));
    }

    public CustomerView create(CustomerRequest request) {
        return CustomerView.of(customers.save(new Customer(request.name(), request.email(), request.country())));
    }

    Customer load(Long id) {
        return customers.findById(id).orElseThrow(() -> new NotFoundException("Customer not found: " + id));
    }
}
