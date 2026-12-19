package com.atelierflow.service;

import com.atelierflow.domain.Order;
import com.atelierflow.domain.OrderStatus;
import com.atelierflow.dto.AtelierDtos.DashboardSummaryResponse;
import com.atelierflow.dto.AtelierDtos.UpcomingDeliveryDto;
import com.atelierflow.repository.*;
import com.atelierflow.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class DashboardReportService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final PaymentRepository paymentRepository;
    private final ExpenseRepository expenseRepository;
    private final InventoryItemRepository inventoryRepository;

    public DashboardReportService(
            OrderRepository orderRepository,
            CustomerRepository customerRepository,
            PaymentRepository paymentRepository,
            ExpenseRepository expenseRepository,
            InventoryItemRepository inventoryRepository) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.paymentRepository = paymentRepository;
        this.expenseRepository = expenseRepository;
        this.inventoryRepository = inventoryRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary() {
        UUID workshopId = TenantContext.requireWorkshopId();
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);

        List<Order> orders = orderRepository.findAllByWorkshopIdAndDeletedAtIsNullOrderByCreatedAtDesc(workshopId);

        long inProgress = orders.stream()
                .filter(o -> o.getStatus() != OrderStatus.DELIVERED && o.getStatus() != OrderStatus.CANCELLED)
                .count();
        long completed = orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.READY || o.getStatus() == OrderStatus.DELIVERED)
                .count();
        long overdue = orders.stream()
                .filter(o -> o.getDueDate() != null && o.getDueDate().isBefore(today)
                        && o.getStatus() != OrderStatus.DELIVERED && o.getStatus() != OrderStatus.CANCELLED)
                .count();

        long totalPayments = paymentRepository.sumAllByWorkshop(workshopId);
        long totalRemaining = 0;
        for (Order o : orders) {
            if (o.getStatus() != OrderStatus.CANCELLED) {
                long paid = paymentRepository.sumPaidByOrder(workshopId, o.getId());
                totalRemaining += Math.max(0, o.getAgreedPrice() - paid);
            }
        }

        long monthlyExpenses = expenseRepository.sumByWorkshopAndDateBetween(workshopId, monthStart, today);
        long totalCustomers = customerRepository.searchByWorkshop(workshopId, null).size();
        long lowStock = inventoryRepository.findAllByWorkshopIdAndDeletedAtIsNullOrderByNameAsc(workshopId).stream()
                .filter(i -> i.getQuantity().compareTo(i.getAlertThreshold()) <= 0)
                .count();

        List<UpcomingDeliveryDto> upcoming = orders.stream()
                .filter(o -> o.getDueDate() != null && o.getStatus() != OrderStatus.DELIVERED && o.getStatus() != OrderStatus.CANCELLED)
                .sorted(Comparator.comparing(Order::getDueDate))
                .limit(8)
                .map(o -> {
                    long paid = paymentRepository.sumPaidByOrder(workshopId, o.getId());
                    long remaining = Math.max(0, o.getAgreedPrice() - paid);
                    return new UpcomingDeliveryDto(
                            o.getId(), o.getOrderNumber(), o.getCustomer().getFullName(),
                            o.getDueDate(), o.getDueDate().isBefore(today), remaining
                    );
                })
                .toList();

        return new DashboardSummaryResponse(
                inProgress, completed, overdue, totalCustomers,
                totalPayments, totalRemaining, monthlyExpenses, lowStock, upcoming
        );
    }

    private String csvCell(String value) {
        String safe = value == null ? "" : value.replace("\r", " ").replace("\n", " ").replace("\t", " ");
        String trimmed = safe.stripLeading();
        if (!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    @Transactional(readOnly = true)
    public String exportOrdersCsv() {
        UUID workshopId = TenantContext.requireWorkshopId();
        List<Order> orders = orderRepository.findAllByWorkshopIdAndDeletedAtIsNullOrderByCreatedAtDesc(workshopId);
        StringBuilder sb = new StringBuilder("Numero;Client;Statut;Prix_FCFA;Paye_FCFA;Reste_FCFA;Livraison\n");
        for (Order o : orders) {
            long paid = paymentRepository.sumPaidByOrder(workshopId, o.getId());
            long remaining = Math.max(0, o.getAgreedPrice() - paid);
            sb.append(csvCell(o.getOrderNumber())).append(';')
              .append(csvCell(o.getCustomer().getFullName())).append(';')
              .append(csvCell(o.getStatus().name())).append(';')
              .append(csvCell(Long.toString(o.getAgreedPrice()))).append(';')
              .append(csvCell(Long.toString(paid))).append(';')
              .append(csvCell(Long.toString(remaining))).append(';')
              .append(csvCell(o.getDueDate() != null ? o.getDueDate().toString() : "")).append('\n');
        }
        return sb.toString();
    }
}
