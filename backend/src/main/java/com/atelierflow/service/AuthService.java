package com.atelierflow.service;

import com.atelierflow.domain.RefreshToken;
import com.atelierflow.domain.RoleCode;
import com.atelierflow.domain.UiMode;
import com.atelierflow.domain.User;
import com.atelierflow.domain.Workshop;
import com.atelierflow.dto.AuthDtos.*;
import com.atelierflow.repository.RefreshTokenRepository;
import com.atelierflow.repository.UserRepository;
import com.atelierflow.repository.WorkshopRepository;
import com.atelierflow.security.AtelierUserDetails;
import com.atelierflow.security.JwtService;
import com.atelierflow.security.PasswordPolicy;
import com.atelierflow.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
public class AuthService {

    private final WorkshopRepository workshopRepository;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(
            WorkshopRepository workshopRepository,
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            AuditService auditService) {
        this.workshopRepository = workshopRepository;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        PasswordPolicy.validate(req.password());
        if (userRepository.existsByPhone(req.phone().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce numéro de téléphone est déjà utilisé");
        }
        String normalizedEmail = req.email() != null && !req.email().isBlank() ? req.email().trim().toLowerCase() : null;
        if (normalizedEmail != null && userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet email est déjà utilisé");
        }

        UiMode uiMode = req.preferredUiMode() != null ? req.preferredUiMode() : UiMode.SIMPLE;

        Workshop workshop = new Workshop();
        workshop.setName(req.workshopName().trim());
        workshop.setPhone(req.phone().trim());
        workshop.setAddress(req.address() != null ? req.address().trim() : null);
        workshop.setCity(req.city() != null && !req.city().isBlank() ? req.city().trim() : "Abidjan");
        workshop.setCurrency("XOF");
        workshop.setDefaultUiMode(uiMode);
        workshop = workshopRepository.save(workshop);

        User owner = new User();
        owner.setWorkshop(workshop);
        owner.setFullName(req.fullName().trim());
        owner.setPhone(req.phone().trim());
        owner.setEmail(normalizedEmail);
        owner.setPasswordHash(passwordEncoder.encode(req.password()));
        owner.setRole(RoleCode.OWNER);
        owner.setPreferredUiMode(uiMode);
        owner = userRepository.save(owner);

        auditService.log(workshop.getId(), owner.getId(), "WORKSHOP_REGISTERED", "Workshop", workshop.getId(),
                "Création de l'atelier " + workshop.getName());

        return issueTokens(owner, workshop);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        String identifier = req.identifier().trim();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(identifier, req.password()));

        User user = userRepository.findByPhoneOrEmailWithWorkshop(identifier)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides"));

        auditService.log(user.getWorkshop().getId(), user.getId(), "USER_LOGIN", "User", user.getId(), null);
        return issueTokens(user, user.getWorkshop());
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse refresh(RefreshRequest req) {
        String hash = jwtService.hashToken(req.refreshToken());
        RefreshToken stored = refreshTokenRepository.findActiveTokenForUpdate(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token invalide"));

        if (stored.getExpiresAt().isBefore(Instant.now())) {
            stored.setRevoked(true);
            refreshTokenRepository.save(stored);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Session expirée, veuillez vous reconnecter");
        }

        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        User user = stored.getUser();
        if (!user.isActive() || user.getDeletedAt() != null || !user.getWorkshop().isActive()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Compte désactivé, veuillez contacter le propriétaire de l'atelier");
        }
        return issueTokens(user, user.getWorkshop());
    }

    @Transactional
    public void logout(RefreshRequest req) {
        String hash = jwtService.hashToken(req.refreshToken());
        refreshTokenRepository.findActiveTokenForUpdate(hash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    @Transactional(readOnly = true)
    public UserSummary currentUser() {
        AtelierUserDetails details = TenantContext.requireCurrentUser();
        User user = userRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(details.getUserId(), details.getWorkshopId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
        return toSummary(user, user.getWorkshop());
    }

    private AuthResponse issueTokens(User user, Workshop workshop) {
        AtelierUserDetails principal = new AtelierUserDetails(user);
        String accessToken = jwtService.generateAccessToken(principal);
        String rawRefresh = jwtService.generateOpaqueRefreshToken();

        RefreshToken refreshEntity = new RefreshToken();
        refreshEntity.setUser(user);
        refreshEntity.setTokenHash(jwtService.hashToken(rawRefresh));
        refreshEntity.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        refreshTokenRepository.save(refreshEntity);

        return new AuthResponse(accessToken, rawRefresh, toSummary(user, workshop));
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
