package com.atelierflow.dto;

import com.atelierflow.domain.UiMode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class UserDtos {

    public record UpdateProfileRequest(
            @Size(max = 150) String fullName,
            @Size(max = 40) String phone,
            @Email @Size(max = 180) String email
    ) {}

    public record UpdateWorkshopRequest(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 40) String phone,
            @Size(max = 255) String address,
            @Size(max = 100) String city,
            String currency,
            UiMode defaultUiMode,
            String timezone
    ) {}
}