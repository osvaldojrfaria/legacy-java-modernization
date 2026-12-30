package io.github.osvaldojrfaria.billing.repository;

import io.github.osvaldojrfaria.billing.model.Invoice;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findByCustomerIdAndIssueDateBetweenOrderByIssueDateAscIdAsc(Long customerId, LocalDate from, LocalDate to);

    @Query("select i from Invoice i where i.status = OPEN and i.dueDate < :date order by i.id")
    List<Invoice> findOverdue(LocalDate date);
}
