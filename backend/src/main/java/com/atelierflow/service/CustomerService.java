package com.atelierflow.service;

import com.atelierflow.domain.Customer;
import com.atelierflow.dto.OperationDtos.CustomerRequest;
import com.atelierflow.dto.OperationDtos.CustomerResponse;
import com.atelierflow.repository.CustomerRepository;
import com.atelierflow.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> search(String query) {
        UUID workshopId = TenantContext.requireWorkshopId();
        return customerRepository.searchByWorkshop(workshopId, query)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponse getById(UUID id) {
        UUID workshopId = TenantContext.requireWorkshopId();
        Customer customer = customerRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(id, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Client introuvable"));
        return toResponse(customer);
    }

    @Transactional
    public CustomerResponse create(CustomerRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        if (req.id() != null && customerRepository.existsById(req.id())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Identifiant client déjà utilisé");
        }
        Customer customer = new Customer();
        customer.setId(req.id());
        customer.setWorkshopId(workshopId);
        applyFields(customer, req);
        return toResponse(customerRepository.save(customer));
    }

    @Transactional
    public CustomerResponse update(UUID id, CustomerRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        Customer customer = customerRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(id, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Client introuvable"));
        applyFields(customer, req);
        return toResponse(customerRepository.save(customer));
    }

    @Transactional
    public void delete(UUID id) {
        UUID workshopId = TenantContext.requireWorkshopId();
        Customer customer = customerRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(id, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Client introuvable"));
        customer.setDeletedAt(Instant.now());
        customerRepository.save(customer);
    }

    private void applyFields(Customer c, CustomerRequest req) {
        c.setFullName(req.fullName().trim());
        c.setPhone(req.phone().trim());
        c.setNeighborhoodAddress(req.neighborhoodAddress() != null ? req.neighborhoodAddress().trim() : null);
        c.setNotes(req.notes());
        c.setPhotoUrl(req.photoUrl());
    }

    private CustomerResponse toResponse(Customer c) {
        return new CustomerResponse(
                c.getId(), c.getFullName(), c.getPhone(), c.getNeighborhoodAddress(),
                c.getNotes(), c.getPhotoUrl(), c.getCreatedAt(), c.getUpdatedAt()
        );
    }
}
