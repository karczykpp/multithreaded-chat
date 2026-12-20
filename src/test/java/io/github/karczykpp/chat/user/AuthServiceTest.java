package io.github.karczykpp.chat.user;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AuthServiceTest {
    private final AuthService authService = new AuthService(new InMemoryUserRepository());

    @Test
    void shouldLoginWithCorrectPassword() {
        authService.register("anna", "password");
        assertTrue(authService.login("anna", "password"));
    }

    @Test
    void shouldRejectLoginWithIncorrectPassword() {
        authService.register("anna", "password");
        assertFalse(authService.login("anna", "wrongpassword"));
    }

    @Test
    void shouldRejectLoginForNonexistentUser() {
        assertFalse(authService.login("nonexistent", "password"));
    }
}
