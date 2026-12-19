package com.atelierflow.service;

import com.atelierflow.domain.RoleCode;
import com.atelierflow.domain.UiMode;
import com.atelierflow.domain.User;
import com.atelierflow.domain.Workshop;
import com.atelierflow.dto.AuthDtos.UserSummary;
import com.atelierflow.dto.UserDtos.UpdateProfileRequest;
import com.atelierflow.dto.UserDtos.UpdateWorkshopRequest;
import com.atelierflow.dto.WorkshopDtos.CreateUserRequest;
import com.atelierflow.dto.WorkshopDtos.UpdateUserRequest;
import com.atelierflow.dto.WorkshopDtos.UserResponse;
import com.atelierflow.repository.UserRepository;
import com.atelierflow.repository.WorkshopRepository;
import com.atelierflow.security.TenantContext;
import com.atelierflow.security.PasswordPolicy;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final WorkshopRepository workshopRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserService(
            UserRepository userRepository,
            WorkshopRepository workshopRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService) {
        this.userRepository = userRepository;
        this.workshopRepository = workshopRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listWorkshopUsers() {
        UUID workshopId = TenantContext.requireWorkshopId();
        return userRepository.findAllByWorkshopIdAndDeletedAtIsNullOrderByCreatedAtAsc(workshopId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest req) {
        PasswordPolicy.validate(req.password());
        UUID workshopId = TenantContext.requireWorkshopId();
        UUID actorId = TenantContext.requireUserId();

        if (req.role() == RoleCode.OWNER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de créer un second propriétaire");
        }
        if (userRepository.existsByPhone(req.phone().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce numéro de téléphone est déjà utilisé");
        }
        String normalizedEmail = req.email() != null && !req.email().isBlank() ? req.email().trim().toLowerCase() : null;
        if (normalizedEmail != null && userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet email est déjà utilisé");
        }

        Workshop workshop = workshopRepository.findById(workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Atelier introuvable"));

        User user = new User();
        user.setWorkshop(workshop);
        user.setFullName(req.fullName().trim());
        user.setPhone(req.phone().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(req.role());
        user.setPreferredUiMode(req.preferredUiMode() != null ? req.preferredUiMode() : workshop.getDefaultUiMode());
        user = userRepository.save(user);

        auditService.log(workshopId, actorId, "USER_CREATED", "User", user.getId(), "Rôle: " + user.getRole());
        return toResponse(user);
    }

    @Transactional
    public UserResponse updateUser(UUID targetUserId, UpdateUserRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        UUID actorId = TenantContext.requireUserId();

        User target = userRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(targetUserId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Collaborateur introuvable"));

        if (req.fullName() != null && !req.fullName().isBlank()) {
            target.setFullName(req.fullName().trim());
        }
        if (req.role() != null && target.getRole() != RoleCode.OWNER && req.role() != RoleCode.OWNER) {
            target.setRole(req.role());
        }
        if (req.preferredUiMode() != null) {
            target.setPreferredUiMode(req.preferredUiMode());
        }
        if (req.active() != null && target.getRole() != RoleCode.OWNER) {
            target.setActive(req.active());
        }

        target = userRepository.save(target);
        auditService.log(workshopId, actorId, "USER_UPDATED", "User", target.getId(), null);
        return toResponse(target);
    }

    @Transactional
    public void deleteUser(UUID targetUserId) {
        UUID workshopId = TenantContext.requireWorkshopId();
        UUID actorId = TenantContext.requireUserId();

        User target = userRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(targetUserId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Collaborateur introuvable"));

        if (target.getRole() == RoleCode.OWNER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le propriétaire de l'atelier ne peut pas être supprimé");
        }

        target.setActive(false);
        target.setDeletedAt(Instant.now());
        userRepository.save(target);
        auditService.log(workshopId, actorId, "USER_DELETED", "User", target.getId(), null);
    }

    private UserResponse toResponse(User u) {
        return new UserResponse(
                u.getId(), u.getWorkshop().getId(), u.getFullName(), u.getPhone(),
                u.getEmail(), u.getRole(), u.getPreferredUiMode(), u.isActive(), u.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public UserSummary getCurrentUser() {
        UUID workshopId = TenantContext.requireWorkshopId();
        UUID userId = TenantContext.requireUserId();
        User user = userRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(userId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
        return toSummary(user, user.getWorkshop());
    }

    @Transactional
    public UserSummary updateCurrentUser(UpdateProfileRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        UUID userId = TenantContext.requireUserId();
        User user = userRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(userId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));

        if (req.fullName() != null && !req.fullName().isBlank()) {
            user.setFullName(req.fullName().trim());
        }
        if (req.phone() != null && !req.phone().isBlank()) {
            if (userRepository.existsByPhone(req.phone().trim()) &&
                    !user.getPhone().equals(req.phone().trim())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce numéro de téléphone est déjà utilisé");
            }
            user.setPhone(req.phone().trim());
        }
        if (req.email() != null && !req.email().isBlank()) {
            String normalizedEmail = req.email().trim().toLowerCase();
            if (userRepository.existsByEmail(normalizedEmail) &&
                    (user.getEmail() == null || !user.getEmail().equals(normalizedEmail))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet email est déjà utilisé");
            }
            user.setEmail(normalizedEmail);
        }

        user = userRepository.save(user);
        return toSummary(user, user.getWorkshop());
    }

    @Transactional
    public UserSummary updateCurrentUserWorkshop(UpdateWorkshopRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        UUID userId = TenantContext.requireUserId();
        User user = userRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(userId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));

        user.getWorkshop().setName(req.name().trim());
        if (req.phone() != null && !req.phone().isBlank()) {
            user.getWorkshop().setPhone(req.phone().trim());
        }
        user.getWorkshop().setAddress(req.address() != null ? req.address().trim() : null);
        if (req.city() != null && !req.city().isBlank()) {
            user.getWorkshop().setCity(req.city().trim());
        }
        if (req.currency() != null && !req.currency().isBlank()) {
            user.getWorkshop().setCurrency(req.currency().trim());
        }
        if (req.defaultUiMode() != null) {
            user.getWorkshop().setDefaultUiMode(req.defaultUiMode());
        }
        if (req.timezone() != null && !req.timezone().isBlank()) {
            user.getWorkshop().setTimezone(req.timezone().trim());
        }

        Workshop savedWorkshop = workshopRepository.save(user.getWorkshop());
        user.setWorkshop(savedWorkshop);
        return toSummary(user, user.getWorkshop());
    }

    private UserSummary toSummary(User user, Workshop workshop) {
        return new UserSummary(
                user.getId(),
                workshop.getId(),
                workshop.getName(),
                user.getFullName(),
                user.getPhone(),
                user.getEmail(),
                user.getRole(),
                user.getPreferredUiMode(),
                workshop.getCurrency(),
                workshop.getTimezone()
        );
    }
}
