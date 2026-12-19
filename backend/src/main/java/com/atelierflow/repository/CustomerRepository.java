package com.atelierflow.repository;

import com.atelierflow.domain.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    @Query("""
            SELECT c FROM Customer c
            WHERE c.workshopId = :workshopId AND c.deletedAt IS NULL
            AND (:q IS NULL OR :q = '' OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :q, '%')) OR c.phone LIKE CONCAT('%', :q, '%'))
            ORDER BY c.fullName ASC
            """)
    List<Customer> searchByWorkshop(@Param("workshopId") UUID workshopId, @Param("q") String query);

    Optional<Customer> findByIdAndWorkshopIdAndDeletedAtIsNull(UUID id, UUID workshopId);
}
