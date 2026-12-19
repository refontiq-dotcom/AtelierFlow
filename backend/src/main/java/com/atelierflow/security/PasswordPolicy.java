package com.atelierflow.security;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

/**
 * BCrypt accepts at most 72 bytes. Character-count validation alone is not
 * sufficient for UTF-8 passwords containing accented or other Unicode chars.
 */
public final class PasswordPolicy {

    private static final int BCRYPT_MAX_BYTES = 72;

    private PasswordPolicy() {}

    public static void validate(String password) {
        if (password != null && password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le mot de passe ne doit pas dépasser 72 octets en UTF-8"
            );
        }
    }
}
