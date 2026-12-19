package com.atelierflow.service;

import com.atelierflow.domain.OrderItem;
import com.atelierflow.domain.ProductionTask;
import com.atelierflow.domain.User;
import com.atelierflow.dto.AtelierDtos.CreateTaskRequest;
import com.atelierflow.dto.AtelierDtos.TaskResponse;
import com.atelierflow.dto.AtelierDtos.UpdateTaskRequest;
import com.atelierflow.repository.ProductionTaskRepository;
import com.atelierflow.repository.UserRepository;
import com.atelierflow.security.TenantContext;
import com.atelierflow.security.AtelierUserDetails;
import org.springframework.security.access.AccessDeniedException;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class ProductionService {

    private final ProductionTaskRepository taskRepository;
    private final UserRepository userRepository;
    private final EntityManager entityManager;

    public ProductionService(
            ProductionTaskRepository taskRepository,
            UserRepository userRepository,
            EntityManager entityManager) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasks() {
        UUID workshopId = TenantContext.requireWorkshopId();
        return taskRepository.findAllByWorkshopIdOrderByDisplayOrderAscCreatedAtAsc(workshopId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public TaskResponse createTask(CreateTaskRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        OrderItem item = entityManager.find(OrderItem.class, req.orderItemId());
        if (item == null || !item.getOrder().getWorkshopId().equals(workshopId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vêtement de commande introuvable");
        }

        ProductionTask task = new ProductionTask();
        task.setWorkshopId(workshopId);
        task.setOrderItem(item);
        task.setTitle(req.title().trim());
        task.setDueDate(req.dueDate());
        task.setComments(req.comments());

        if (req.assignedToUserId() != null) {
            User assignee = userRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(req.assignedToUserId(), workshopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employé introuvable"));
            task.setAssignedToUser(assignee);
        }

        return toResponse(taskRepository.save(task));
    }

    @Transactional
    public TaskResponse updateTask(UUID taskId, UpdateTaskRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        ProductionTask task = taskRepository.findByIdAndWorkshopId(taskId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tâche introuvable"));
        AtelierUserDetails currentUser = TenantContext.requireCurrentUser();
        if (currentUser.getRole() == com.atelierflow.domain.RoleCode.TAILOR) {
            if (task.getAssignedToUser() == null || !task.getAssignedToUser().getId().equals(currentUser.getUserId())) {
                throw new AccessDeniedException("Une couturière ne peut modifier que ses propres tâches attribuées");
            }
            if (req.assignedToUserId() != null) {
                throw new AccessDeniedException("Une couturière ne peut pas réattribuer une tâche");
            }
        }

        if (req.status() != null) task.setStatus(req.status());
        if (req.comments() != null) task.setComments(req.comments());
        if (req.assignedToUserId() != null) {
            User assignee = userRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(req.assignedToUserId(), workshopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employé introuvable"));
            task.setAssignedToUser(assignee);
        }

        return toResponse(taskRepository.save(task));
    }

    private TaskResponse toResponse(ProductionTask t) {
        return new TaskResponse(
                t.getId(),
                t.getOrderItem().getId(),
                t.getOrderItem().getGarmentLabel(),
                t.getOrderItem().getOrder().getOrderNumber(),
                t.getTitle(),
                t.getStatus(),
                t.getAssignedToUser() != null ? t.getAssignedToUser().getId() : null,
                t.getAssignedToUser() != null ? t.getAssignedToUser().getFullName() : null,
                t.getDueDate(),
                t.getComments()
        );
    }
}
