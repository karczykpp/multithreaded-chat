package io.github.karczykpp.chat.message;

import io.github.karczykpp.chat.user.InMemoryUserRepository;
import io.github.karczykpp.chat.user.User;
import io.github.karczykpp.chat.user.UserRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class InMemoryMessageRepositoryTest {
    UserRepository users = new InMemoryUserRepository();
    MessageRepository messages = new InMemoryMessageRepository(users);

    @Test
    void shouldSaveAndFindConversation() {
        users.save(new User("anna", "hash"));
        users.save(new User("bob", "hash"));

        messages.save("anna", "bob", "Hello Bob!");
        messages.save("bob", "anna", "Hi Anna!");

        assertEquals(2, messages.findConversation("anna", "bob").size());
    }
}
