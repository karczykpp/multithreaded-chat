package io.github.karczykpp.chat.server;

import io.github.karczykpp.chat.user.InMemoryUserRepository;
import io.github.karczykpp.chat.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LoginTest {
    private ChatServer server;

    @BeforeEach
    void startServer() throws Exception {
        UserRepository users = new InMemoryUserRepository();
        server = TestServer.create();
        server.start();
    }

    @AfterEach
    void stopServer() throws Exception {
        server.stop();
    }

    @Test
    void shouldReturnErrorForInvalidJson() throws Exception {
        try (TestClient client = new TestClient(server.getPort())) {
            assertEquals("""
                {"type":"ERROR","payload":"Invalid JSON"}""", client.send("hej"));
        }
    }

    @Test
    void shouldRegisterAndLogin() throws Exception {
        try (TestClient client = new TestClient(server.getPort())) {
            assertEquals("""
                {"type":"OK"}""", client.send("""
                {"type":"REGISTER","payload":{"username":"anna","password":"password"}}"""));

            assertEquals("""
                {"type":"OK"}""", client.send("""
                {"type":"LOGIN","payload":{"username":"anna","password":"password"}}"""));
        }
    }

    @Test
    void shouldRejectTakenUsername() throws Exception {
        try (TestClient client = new TestClient(server.getPort())) {
            assertEquals("""
                {"type":"OK"}""", client.send("""
                {"type":"REGISTER","payload":{"username":"anna","password":"password"}}"""));

            assertEquals("""
                {"type":"ERROR","payload":"Username is taken"}""", client.send("""
                {"type":"REGISTER","payload":{"username":"anna","password":"password"}}"""));
        }
    }

    @Test
    void shouldReturnErrorForUnknownCommand() throws Exception {
        try (TestClient client = new TestClient(server.getPort())) {
            assertEquals("""
                {"type":"ERROR","payload":"Unknown command"}""", client.send("""
                {"type":"UNKNOWN_COMMAND"}"""));
        }
    }

    @Test
    void shouldRejectWrongPassword() throws Exception {
        try (TestClient client = new TestClient(server.getPort())) {
            client.send("""
                {"type":"REGISTER","payload":{"username":"anna","password":"password"}}""");

            assertEquals("""
                {"type":"ERROR","payload":"Invalid username or password"}""", client.send("""
                {"type":"LOGIN","payload":{"username":"anna","password":"wrong"}}"""));
        }
    }

    @Test
    void shouldReturnErrorForMissingCredentials() throws Exception {
        try (TestClient client = new TestClient(server.getPort())) {
            assertEquals("""
                {"type":"ERROR","payload":"Username and password are required"}""", client.send("""
                {"type":"LOGIN"}"""));
        }
    }

    @Test
    void shouldReturnRequestIdFromRequest() throws Exception {
        try (TestClient client = new TestClient(server.getPort())) {
            assertEquals("""
                {"type":"ERROR","requestId":"7","payload":"Unknown command"}""", client.send("""
                {"type":"UNKNOWN_COMMAND","requestId":"7"}"""));
        }
    }

    @Test
    void shouldRejectSecondLoginOfSameUser() throws Exception {
        try (TestClient first = new TestClient(server.getPort());
             TestClient second = new TestClient(server.getPort())) {
            first.send("""
            {"type":"REGISTER","payload":{"username":"anna","password":"password"}}""");

            assertEquals("""
            {"type":"OK"}""", first.send("""
            {"type":"LOGIN","payload":{"username":"anna","password":"password"}}"""));

            assertEquals("""
            {"type":"ERROR","payload":"User is already online"}""", second.send("""
            {"type":"LOGIN","payload":{"username":"anna","password":"password"}}"""));
        }
    }

    @Test
    void shouldRejectLoginWhenAlreadyLoggedIn() throws Exception {
        try (TestClient client = new TestClient(server.getPort())) {
            client.send("""
            {"type":"REGISTER","payload":{"username":"anna","password":"password"}}""");

            assertEquals("""
            {"type":"OK"}""", client.send("""
            {"type":"LOGIN","payload":{"username":"anna","password":"password"}}"""));

            assertEquals("""
            {"type":"ERROR","payload":"Already logged in"}""", client.send("""
            {"type":"LOGIN","payload":{"username":"anna","password":"password"}}"""));
        }
    }

    @Test
    void shouldReturnOtherUsersWithStatus() throws Exception {
        try (TestClient anna = new TestClient(server.getPort());
             TestClient bartek = new TestClient(server.getPort())) {
            for (String name : List.of("anna", "bartek", "ola")) {
                anna.send("""
                {"type":"REGISTER","payload":{"username":"%s","password":"password"}}""".formatted(name));
            }
            bartek.send("""
            {"type":"LOGIN","payload":{"username":"bartek","password":"password"}}""");
            anna.send("""
            {"type":"LOGIN","payload":{"username":"anna","password":"password"}}""");

            assertEquals("""
            {"type":"OK","payload":[{"username":"bartek","online":true},{"username":"ola","online":false}]}""", anna.send("""
            {"type":"GET_USERS"}"""));
        }
    }

    @Test
    void shouldNotifyOthersAboutLoginAndDisconnect() throws Exception {
        try (TestClient anna = new TestClient(server.getPort());
             TestClient bartek = new TestClient(server.getPort())) {
            for (String name : List.of("anna", "bartek")) {
                anna.send("""
                {"type":"REGISTER","payload":{"username":"%s","password":"password"}}""".formatted(name));
            }
            anna.send("""
            {"type":"LOGIN","payload":{"username":"anna","password":"password"}}""");

            bartek.send("""
            {"type":"LOGIN","payload":{"username":"bartek","password":"password"}}""");
            assertEquals("""
            {"type":"USER_STATUS","payload":{"username":"bartek","online":true}}""", anna.receiveStatus());

            bartek.close();
            assertEquals("""
            {"type":"USER_STATUS","payload":{"username":"bartek","online":false}}""", anna.receiveStatus());
        }
    }
}
