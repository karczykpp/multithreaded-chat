package io.github.karczykpp.chat.user;

import io.github.karczykpp.chat.database.Database;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;

import java.util.List;
import java.util.Optional;

import static org.junit.Assert.*;

@Testcontainers
public class PostgresUserRepositoryTest {

    @Container
    private final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    private UserRepository users;

    @BeforeEach
    void setUp() throws Exception {
        DataSource dataSource = Database.connect(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Database.createTables(dataSource);
        users = new PostgresUserRepository(dataSource);
    }

    @Test
    void shouldSaveAndFindUser() {
        User anna = new User("anna", "hash");

        assertTrue(users.save(anna));
        assertEquals(Optional.of(anna), users.findByUsername("anna"));
    }

    @Test
    void shouldRejectDuplicateUsername() {
        User anna =  new User("anna", "hash");
        assertTrue(users.save(anna));
        assertFalse(users.save(anna));
    }

    @Test
    void shouldNotAllowSqlInjection() {
        User maliciousUser = new User("malicious'; DROP TABLE users; --", "hash");
        assertTrue(users.save(maliciousUser));
        assertEquals(Optional.of(maliciousUser), users.findByUsername("malicious'; DROP TABLE users; --"));
    }

    @Test
    void shouldFindAllUsernamesInOrder() {
        users.save(new User("bartek", "hash"));
        users.save(new User("anna", "hash"));

        assertEquals(List.of("anna", "bartek"), users.findAllUsernames());
    }
}
