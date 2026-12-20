package io.github.karczykpp.chat.message;

import io.github.karczykpp.chat.database.Database;
import io.github.karczykpp.chat.user.PostgresUserRepository;
import io.github.karczykpp.chat.user.User;
import io.github.karczykpp.chat.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
public class PostgresMessageRepositoryTest {

    @Container
    private final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    private MessageRepository messages;

    @BeforeEach
    void setUp() throws Exception {
        DataSource dataSource = Database.connect(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Database.createTables(dataSource);

        UserRepository users = new PostgresUserRepository(dataSource);
        users.save(new User("anna", "hash"));
        users.save(new User("bartek", "hash"));
        users.save(new User("ola", "hash"));

        messages = new PostgresMessageRepository(dataSource);
    }

    @Test
    void shouldReturnConversationInOrder() {
        assertTrue(messages.save("anna", "bartek", "hej"));
        assertTrue(messages.save("bartek", "anna", "cześć"));

        List<Message> expected = List.of(
                new Message("anna", "hej"),
                new Message("bartek", "cześć"));

        assertEquals(expected, messages.findConversation("anna", "bartek"));
        assertEquals(expected, messages.findConversation("bartek", "anna"));
    }

    @Test
    void shouldNotReturnMessagesFromOtherConversations() {
        messages.save("anna", "ola", "sekret");
        messages.save("ola", "bartek", "hej");

        assertTrue(messages.findConversation("anna", "bartek").isEmpty());
    }

    @Test
    void shouldRejectMessageToUnknownUser() {
        assertFalse(messages.save("anna", "nobody", "hej"));
    }
}
