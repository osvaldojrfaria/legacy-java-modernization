package io.github.osvaldojrfaria.billing.repository;

import io.github.osvaldojrfaria.billing.model.Customer;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    @Query("select c from Customer c where lower(c.name) like concat('%', lower(:name), '%') order by c.id")
    List<Customer> search(String name);
}
