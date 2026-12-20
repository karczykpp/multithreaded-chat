package io.github.karczykpp.chat.message;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PostgresMessageRepository implements MessageRepository {
    private final DataSource dataSource;

    public PostgresMessageRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public boolean save(String from, String to, String content) {
        String sql = """
            INSERT INTO messages (sender_id, receiver_id, content)
            SELECT sender.id, receiver.id, ?
            FROM users sender, users receiver
            WHERE sender.username = ? AND receiver.username = ?
            """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, content);
            statement.setString(2, from);
            statement.setString(3, to);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot save message", e);
        }
    }

    @Override
    public List<Message> findConversation(String first, String second) {
        String sql = """
                SELECT sender.username, m.content
                FROM messages m
                JOIN users sender on sender.id = m.sender_id
                JOIN users receiver on receiver.id = m.receiver_id
                WHERE (sender.username = ? AND receiver.username = ?)
                   OR (sender.username = ? AND receiver.username = ?)
                ORDER BY m.id
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, first);
            statement.setString(2, second);
            statement.setString(3, second);
            statement.setString(4, first);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Message> messages = new ArrayList<>();
                while (resultSet.next()) {
                    String sender = resultSet.getString("username");
                    String content = resultSet.getString("content");
                    messages.add(new Message(sender, content));
                }
                return messages;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot find conversation", e);
        }
    }
}
