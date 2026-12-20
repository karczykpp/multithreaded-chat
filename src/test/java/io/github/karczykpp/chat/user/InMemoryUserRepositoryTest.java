package io.github.karczykpp.chat.user;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class InMemoryUserRepositoryTest {

    @Test
    void shouldRejectDuplicateUsername() {
        UserRepository users = new InMemoryUserRepository();
        User anna = new User("anna", "hash");

        assertTrue(users.save(anna));
        assertFalse(users.save(anna));
    }
}
