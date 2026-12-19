package com.atelierflow.web;

import com.atelierflow.dto.AtelierDtos.AppointmentRequest;
import com.atelierflow.dto.AtelierDtos.AppointmentResponse;
import com.atelierflow.dto.AtelierDtos.UpdateAppointmentStatusRequest;
import com.atelierflow.service.CalendarService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/appointments")
public class CalendarController {

    private final CalendarService calendarService;

    public CalendarController(CalendarService calendarService) {
        this.calendarService = calendarService;
    }

    @GetMapping
    public List<AppointmentResponse> list() {
        return calendarService.listAppointments();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER', 'TAILOR')")
    public ResponseEntity<AppointmentResponse> create(@Valid @RequestBody AppointmentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(calendarService.createAppointment(req));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER', 'TAILOR')")
    public AppointmentResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateAppointmentStatusRequest req) {
        return calendarService.updateStatus(id, req.status());
    }
}
