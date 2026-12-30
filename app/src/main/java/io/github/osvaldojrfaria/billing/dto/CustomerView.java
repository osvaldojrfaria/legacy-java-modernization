package io.github.osvaldojrfaria.billing.dto;

import io.github.osvaldojrfaria.billing.model.Customer;

public record CustomerView(Long id, String name, String email, String country) {

    public static CustomerView of(Customer customer) {
        return new CustomerView(customer.getId(), customer.getName(), customer.getEmail(), customer.getCountry());
    }
}
