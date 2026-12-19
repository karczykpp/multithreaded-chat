package io.github.karczykpp.chat;

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.SQLException;

public class Main {

    public static void main(String[] args) throws IOException, SQLException {
        DataSource dataSource =
        Database.connect("jdbc:postgresql://localhost:5432/chat", "chat", "chat");
        Database.createTables(dataSource);
        ChatServer server = new ChatServer(1100, new AuthService(new PostgresUserRepository(dataSource)), new PostgresMessageRepository(dataSource));
        server.start();
    }
}
