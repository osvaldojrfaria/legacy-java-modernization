package io.github.osvaldojrfaria.billing.repository;

import io.github.osvaldojrfaria.billing.model.Invoice;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    @EntityGraph(attributePaths = {"customer", "payments"})
    List<Invoice> findByCustomerIdAndIssueDateBetweenOrderByIssueDateAscIdAsc(Long customerId, LocalDate from, LocalDate to);

    /** With what the report reads, in one query instead of one more per invoice. */
    @EntityGraph(attributePaths = {"customer", "payments"})
    @Query("select i from Invoice i where i.status = OPEN and i.dueDate < :date order by i.id")
    List<Invoice> findOverdue(LocalDate date);

    /** Waits for whoever is changing the same invoice, so two payments cannot both use the same balance. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invoice i where i.id = :id")
    Optional<Invoice> findForUpdate(Long id);

    /** Numbers have no gaps, so they are given one at a time, until the end of the transaction. */
    @Query(value = "select 1 from pg_advisory_xact_lock(4711)", nativeQuery = true)
    int lockNumbers();
}
