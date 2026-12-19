package com.atelierflow.service;

import com.atelierflow.domain.Expense;
import com.atelierflow.dto.AtelierDtos.ExpenseRequest;
import com.atelierflow.dto.AtelierDtos.ExpenseResponse;
import com.atelierflow.repository.ExpenseRepository;
import com.atelierflow.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;

    public ExpenseService(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> list() {
        UUID workshopId = TenantContext.requireWorkshopId();
        return expenseRepository.findAllByWorkshopIdOrderByExpenseDateDescCreatedAtDesc(workshopId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ExpenseResponse create(ExpenseRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        UUID userId = TenantContext.requireUserId();
        Expense expense = new Expense();
        expense.setWorkshopId(workshopId);
        expense.setCategory(req.category().trim());
        expense.setAmount(req.amount());
        expense.setExpenseDate(req.expenseDate() != null ? req.expenseDate() : LocalDate.now());
        expense.setDescription(req.description());
        expense.setRecordedByUserId(userId);
        return toResponse(expenseRepository.save(expense));
    }

    @Transactional
    public void delete(UUID id) {
        UUID workshopId = TenantContext.requireWorkshopId();
        Expense expense = expenseRepository.findByIdAndWorkshopId(id, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dépense introuvable"));
        expenseRepository.delete(expense);
    }

    private ExpenseResponse toResponse(Expense e) {
        return new ExpenseResponse(
                e.getId(), e.getCategory(), e.getAmount(), e.getExpenseDate(), e.getDescription(), e.getCreatedAt()
        );
    }
}
