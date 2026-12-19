package com.atelierflow.dto;

import com.atelierflow.domain.RoleCode;
import com.atelierflow.domain.UiMode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class WorkshopDtos {

    public record WorkshopResponse(
            UUID id,
            String name,
            String phone,
            String address,
            String city,
            String currency,
            UiMode defaultUiMode,
            Instant updatedAt
    ) {}

    public record UpdateWorkshopRequest(
            @Size(max = 150) String name,
            @Size(max = 40) String phone,
            @Size(max = 255) String address,
            @Size(max = 100) String city,
            UiMode defaultUiMode
    ) {}

    public record CreateUserRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Size(max = 40) String phone,
            @Email @Size(max = 180) String email,
            @NotBlank @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères") String password,
            @NotNull RoleCode role,
            UiMode preferredUiMode
    ) {}

    public record UpdateUserRequest(
            @Size(max = 150) String fullName,
            RoleCode role,
            UiMode preferredUiMode,
            Boolean active
    ) {}

    public record UserResponse(
            UUID id,
            UUID workshopId,
            String fullName,
            String phone,
            String email,
            RoleCode role,
            UiMode preferredUiMode,
            boolean active,
            Instant createdAt
    ) {}
}
