
package com.smartcv.persistence.entity.account;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserEntityTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    @Test
    void createUserWithValidData() {
        User user = new User(
                "nguyenvana",
                "vana@example.com",
                "$2a$12$testPasswordHash"
        );

        assertEquals("nguyenvana", user.getUsername());
        assertEquals("vana@example.com", user.getEmail());
        assertEquals(UserRole.USER, user.getRole());
        assertEquals(UserStatus.ACTIVE, user.getStatus());
    }

    @Test
    void userShouldHaveNoValidationErrorsWhenDataIsValid() {
        User user = new User(
                "nguyenvana",
                "vana@example.com",
                "$2a$12$testPasswordHash"
        );

        assertTrue(validator.validate(user).isEmpty());
    }

    @Test
    void usernameWithInvalidFormatShouldFailValidation() {
        User user = new User(
                "Nguyen Van A",
                "vana@example.com",
                "$2a$12$testPasswordHash"
        );

        assertFalse(validator.validate(user).isEmpty());
    }

    @Test
    void invalidEmailShouldFailValidation() {
        User user = new User(
                "nguyenvana",
                "invalid-email",
                "$2a$12$testPasswordHash"
        );

        assertFalse(validator.validate(user).isEmpty());
    }

    @Test
    void changePasswordHashShouldUpdatePassword() {
        User user = new User(
                "nguyenvana",
                "vana@example.com",
                "old-hash"
        );

        user.changePasswordHash("new-hash");

        assertEquals("new-hash", user.getPasswordHash());
    }

    @Test
    void changeStatusShouldBlockUser() {
        User user = new User(
                "nguyenvana",
                "vana@example.com",
                "password-hash"
        );

        user.changeStatus(UserStatus.BLOCKED);

        assertEquals(UserStatus.BLOCKED, user.getStatus());
    }

    @Test
    void changeStatusShouldReactivateUser() {
        User user = new User(
                "nguyenvana",
                "vana@example.com",
                "password-hash"
        );

        user.changeStatus(UserStatus.BLOCKED);
        user.changeStatus(UserStatus.ACTIVE);

        assertEquals(UserStatus.ACTIVE, user.getStatus());
    }
}
