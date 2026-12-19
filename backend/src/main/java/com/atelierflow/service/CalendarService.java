package com.atelierflow.service;

import com.atelierflow.domain.Appointment;
import com.atelierflow.domain.Customer;
import com.atelierflow.dto.AtelierDtos.AppointmentRequest;
import com.atelierflow.dto.AtelierDtos.AppointmentResponse;
import com.atelierflow.repository.AppointmentRepository;
import com.atelierflow.repository.CustomerRepository;
import com.atelierflow.repository.OrderRepository;
import com.atelierflow.domain.Order;
import com.atelierflow.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class CalendarService {

    private final AppointmentRepository appointmentRepository;
    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;

    public CalendarService(AppointmentRepository appointmentRepository, CustomerRepository customerRepository, OrderRepository orderRepository) {
        this.appointmentRepository = appointmentRepository;
        this.customerRepository = customerRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> listAppointments() {
        UUID workshopId = TenantContext.requireWorkshopId();
        return appointmentRepository.findAllByWorkshopIdOrderByScheduledAtAsc(workshopId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AppointmentResponse updateStatus(UUID appointmentId, String newStatus) {
        UUID workshopId = TenantContext.requireWorkshopId();
        Set<String> allowed = Set.of("SCHEDULED", "COMPLETED", "CANCELLED", "NO_SHOW");
        if (!allowed.contains(newStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Statut inconnu");
        }
        Appointment appt = appointmentRepository.findByIdAndWorkshopId(appointmentId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rendez-vous introuvable"));
        appt.setStatus(newStatus);
        return toResponse(appt);
    }

    @Transactional
    public AppointmentResponse createAppointment(AppointmentRequest req) {
        return createAppointment(req, null);
    }

    /** Avec idHint, l'identifiant fourni par le client est conservé (rendez-vous créés hors ligne). */
    @Transactional
    public AppointmentResponse createAppointment(AppointmentRequest req, UUID idHint) {
        UUID workshopId = TenantContext.requireWorkshopId();
        Customer customer = customerRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(req.customerId(), workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Client introuvable"));

        if (req.orderId() != null) {
            Order order = orderRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(req.orderId(), workshopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable"));
            if (!order.getCustomer().getId().equals(customer.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La commande ne correspond pas au client du rendez-vous");
            }
        }

        if (idHint != null && appointmentRepository.existsById(idHint)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Identifiant de rendez-vous déjà utilisé");
        }
        Appointment appt = new Appointment();
        if (idHint != null) {
            appt.setId(idHint);
        }
        appt.setWorkshopId(workshopId);
        appt.setCustomer(customer);
        appt.setOrderId(req.orderId());
        appt.setTitle(req.title().trim());
        appt.setScheduledAt(req.scheduledAt());
        appt.setNotes(req.notes());
        return toResponse(appointmentRepository.save(appt));
    }

    private AppointmentResponse toResponse(Appointment a) {
        return new AppointmentResponse(
                a.getId(), a.getCustomer().getId(), a.getCustomer().getFullName(),
                a.getOrderId(), a.getTitle(), a.getScheduledAt(), a.getNotes(), a.getStatus()
        );
    }
}
