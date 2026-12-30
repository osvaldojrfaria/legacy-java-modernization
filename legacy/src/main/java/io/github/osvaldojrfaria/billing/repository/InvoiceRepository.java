package io.github.osvaldojrfaria.billing.repository;

import io.github.osvaldojrfaria.billing.model.Invoice;
import java.util.Date;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findByCustomerIdAndIssueDateBetweenOrderByIssueDateAscIdAsc(Long customerId, Date from, Date to);

    @Query("select i from Invoice i where i.status = 'OPEN' and i.dueDate < ?1 order by i.id")
    List<Invoice> findOverdue(Date date);
}
