package com.atelierflow.service;

import com.atelierflow.domain.Customer;
import com.atelierflow.domain.Measurement;
import com.atelierflow.domain.MeasurementProfile;
import com.atelierflow.dto.OperationDtos.MeasurementItemDto;
import com.atelierflow.dto.OperationDtos.MeasurementProfileRequest;
import com.atelierflow.dto.OperationDtos.MeasurementProfileResponse;
import com.atelierflow.repository.CustomerRepository;
import com.atelierflow.repository.MeasurementProfileRepository;
import com.atelierflow.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class MeasurementService {

    private final MeasurementProfileRepository profileRepository;
    private final CustomerRepository customerRepository;

    public MeasurementService(MeasurementProfileRepository profileRepository, CustomerRepository customerRepository) {
        this.profileRepository = profileRepository;
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public List<MeasurementProfileResponse> listByCustomer(UUID customerId) {
        UUID workshopId = TenantContext.requireWorkshopId();
        return profileRepository
                .findAllByWorkshopIdAndCustomerIdAndDeletedAtIsNullOrderByTakenAtDescCreatedAtDesc(workshopId, customerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MeasurementProfileResponse> listAll() {
        UUID workshopId = TenantContext.requireWorkshopId();
        return profileRepository
                .findAllByWorkshopIdAndDeletedAtIsNullOrderByTakenAtDescCreatedAtDesc(workshopId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public MeasurementProfileResponse create(UUID customerId, MeasurementProfileRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        Customer customer = customerRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(customerId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Client introuvable"));

        if (req.id() != null && profileRepository.existsById(req.id())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Identifiant de mensurations déjà utilisé");
        }
        MeasurementProfile profile = new MeasurementProfile();
        profile.setId(req.id());
        profile.setWorkshopId(workshopId);
        profile.setCustomer(customer);
        applyFields(profile, req);
        return toResponse(profileRepository.save(profile));
    }

    @Transactional
    public MeasurementProfileResponse update(UUID profileId, MeasurementProfileRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        MeasurementProfile profile = profileRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(profileId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil de mensurations introuvable"));
        applyFields(profile, req);
        return toResponse(profileRepository.save(profile));
    }

    @Transactional
    public MeasurementProfileResponse duplicate(UUID profileId) {
        UUID workshopId = TenantContext.requireWorkshopId();
        MeasurementProfile source = profileRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(profileId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil de mensurations introuvable"));

        MeasurementProfile copy = new MeasurementProfile();
        copy.setWorkshopId(workshopId);
        copy.setCustomer(source.getCustomer());
        copy.setGarmentType(source.getGarmentType());
        copy.setLabel(source.getLabel() + " (Copie)");
        copy.setTakenAt(LocalDate.now());
        copy.setComments(source.getComments());
        copy.setPhotoUrl(source.getPhotoUrl());

        int idx = 0;
        for (Measurement m : source.getMeasurements()) {
            Measurement item = new Measurement();
            item.setProfile(copy);
            item.setName(m.getName());
            item.setValueCm(m.getValueCm());
            item.setUnit(m.getUnit());
            item.setDisplayOrder(idx++);
            copy.getMeasurements().add(item);
        }
        return toResponse(profileRepository.save(copy));
    }

    private void applyFields(MeasurementProfile profile, MeasurementProfileRequest req) {
        profile.setGarmentType(req.garmentType().trim());
        profile.setLabel(req.label().trim());
        profile.setTakenAt(req.takenAt() != null ? req.takenAt() : LocalDate.now());
        profile.setComments(req.comments());
        profile.setPhotoUrl(req.photoUrl());

        profile.getMeasurements().clear();
        int idx = 0;
        for (MeasurementItemDto dto : req.measurements()) {
            Measurement m = new Measurement();
            m.setProfile(profile);
            m.setName(dto.name().trim());
            m.setValueCm(dto.valueCm());
            m.setUnit(dto.unit() != null && !dto.unit().isBlank() ? dto.unit().trim() : "cm");
            m.setDisplayOrder(idx++);
            profile.getMeasurements().add(m);
        }
    }

    private MeasurementProfileResponse toResponse(MeasurementProfile p) {
        List<MeasurementItemDto> items = p.getMeasurements().stream()
                .map(m -> new MeasurementItemDto(m.getName(), m.getValueCm(), m.getUnit()))
                .toList();
        return new MeasurementProfileResponse(
                p.getId(), p.getCustomer().getId(), p.getGarmentType(), p.getLabel(),
                p.getTakenAt(), p.getComments(), p.getPhotoUrl(), items, p.getCreatedAt()
        );
    }
}
