package io.github.osvaldojrfaria.billing.repository;

import io.github.osvaldojrfaria.billing.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
}
