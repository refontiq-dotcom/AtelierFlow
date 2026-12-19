package com.atelierflow.dto;

import com.atelierflow.domain.RoleCode;
import com.atelierflow.domain.UiMode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class AuthDtos {

    public record RegisterRequest(
            @NotBlank(message = "Le nom de l'atelier est obligatoire") @Size(max = 150) String workshopName,
            @Size(max = 100) String city,
            @Size(max = 255) String address,
            @NotBlank(message = "Votre nom complet est obligatoire") @Size(max = 150) String fullName,
            @NotBlank(message = "Le numéro de téléphone est obligatoire") @Size(max = 40) String phone,
            @Email(message = "Email invalide") @Size(max = 180) String email,
            @NotBlank(message = "Le mot de passe est obligatoire")
            @Size(min = 12, max = 72, message = "Le mot de passe doit contenir entre 12 et 72 caractères")
            String password,
            UiMode preferredUiMode
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Téléphone ou email obligatoire") String identifier,
            @NotBlank(message = "Mot de passe obligatoire") String password
    ) {}

    public record RefreshRequest(
            @NotBlank String refreshToken
    ) {}

    public record UserSummary(
            UUID id,
            UUID workshopId,
            String workshopName,
            String fullName,
            String phone,
            String email,
            RoleCode role,
            UiMode preferredUiMode,
            String currency,
            String timezone
    ) {}

    public record AuthResponse(
            String accessToken,
            String refreshToken,
            UserSummary user
    ) {}
}
