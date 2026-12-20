package io.github.karczykpp.chat.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.postgresql.ds.PGSimpleDataSource;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {

    public static DataSource connect(String url, String user, String password) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(10);
        config.setConnectionTimeout(3000);
        return new HikariDataSource(config);
    }

    public static void createTables(DataSource dataSource) throws IOException, SQLException {
        try (InputStream file = Database.class.getResourceAsStream("/schema.sql");
             Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            String sql = new String(file.readAllBytes(), StandardCharsets.UTF_8);
            statement.execute(sql);
        }
    }
}
