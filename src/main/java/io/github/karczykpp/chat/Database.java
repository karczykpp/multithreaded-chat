package io.github.karczykpp.chat;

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
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setUrl(url);
        dataSource.setUser(user);
        dataSource.setPassword(password);
        return dataSource;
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