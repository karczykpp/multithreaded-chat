package io.github.karczykpp.chat.user;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class PostgresUserRepository implements UserRepository {

    private final DataSource dataSource;

    public PostgresUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public boolean save(User user) {
        String sql = """
                INSERT INTO users (username, password_hash)
                VALUES (?, ?)
                ON CONFLICT (username) DO NOTHING
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, user.username());
            statement.setString(2, user.passwordHash());
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot save user", e);
        }
    }

    @Override
    public Optional<User> findByUsername(String username) {
        String sql = "SELECT username, password_hash FROM users WHERE username = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    String passwordHash = result.getString("password_hash");
                    return Optional.of(new User(username, passwordHash));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot find user", e);
        }
    }

    @Override
    public List<String> findAllUsernames() {
        String sql = "SELECT username FROM users ORDER BY username";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<String> usernames = new java.util.ArrayList<>();
            while (result.next()) {
                usernames.add(result.getString("username"));
            }
            return usernames;
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot find all usernames", e);
        }
    }
}
