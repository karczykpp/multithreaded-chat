package io.github.karczykpp.chat;

import io.github.karczykpp.chat.database.Database;
import io.github.karczykpp.chat.message.PostgresMessageRepository;
import io.github.karczykpp.chat.server.ChatServer;
import io.github.karczykpp.chat.user.AuthService;
import io.github.karczykpp.chat.user.PostgresUserRepository;
import javax.sql.DataSource;
import java.io.IOException;
import java.sql.SQLException;

public class Main {

    public static void main(String[] args) throws IOException, SQLException {
        DataSource dataSource = Database.connect(
                env("DB_URL", "jdbc:postgresql://localhost:5432/chat"),
                env("DB_USER", "chat"),
                env("DB_PASSWORD", "chat"));
        Database.createTables(dataSource);
        ChatServer server = new ChatServer(1100, new AuthService(new PostgresUserRepository(dataSource)), new PostgresMessageRepository(dataSource));
        server.start();
    }

    private static String env(String name, String defaultValue) {
        return System.getenv().getOrDefault(name, defaultValue);
    }
}
