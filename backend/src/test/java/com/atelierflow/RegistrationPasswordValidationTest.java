package com.atelierflow;

import com.atelierflow.dto.AuthDtos.RegisterRequest;
import com.atelierflow.domain.UiMode;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrationPasswordValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @AfterAll
    static void tearDown() {
        Validation.buildDefaultValidatorFactory().close();
    }

    @Test
    void rejectsPasswordsShorterThanTwelveCharacters() {
        RegisterRequest request = requestWithPassword("Short7!");
        assertTrue(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("password")));
    }

    @Test
    void acceptsTwelveCharacterPassphrase() {
        RegisterRequest request = requestWithPassword("monAtelier2026");
        assertFalse(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("password")));
    }

    @Test
    void rejectsPasswordsLongerThanSeventyTwoCharacters() {
        RegisterRequest request = requestWithPassword("a".repeat(73));
        assertTrue(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("password")));
    }

    private RegisterRequest requestWithPassword(String password) {
        return new RegisterRequest(
                "Atelier Test",
                "Abidjan",
                null,
                "Utilisateur Test",
                "+2250700000000",
                null,
                password,
                UiMode.SIMPLE
        );
    }
}
