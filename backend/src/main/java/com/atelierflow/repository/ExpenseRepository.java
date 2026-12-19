package com.atelierflow.repository;

import com.atelierflow.domain.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExpenseRepository extends JpaRepository<Expense, UUID> {
    List<Expense> findAllByWorkshopIdOrderByExpenseDateDescCreatedAtDesc(UUID workshopId);
    Optional<Expense> findByIdAndWorkshopId(UUID id, UUID workshopId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.workshopId = :workshopId AND e.expenseDate >= :from AND e.expenseDate <= :to")
    long sumByWorkshopAndDateBetween(@Param("workshopId") UUID workshopId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
