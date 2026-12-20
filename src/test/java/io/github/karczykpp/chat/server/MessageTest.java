package io.github.karczykpp.chat.server;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MessageTest {
    private ChatServer server;

    @BeforeEach
    void startServer() throws Exception {
        server = TestServer.create();
        server.start();
    }

    @AfterEach
    void stopServer() throws Exception {
        server.stop();
    }

    private void login(TestClient client, String username) throws Exception {
        client.send("""
        {"type":"REGISTER","payload":{"username":"%s","password":"password"}}""".formatted(username));
        client.send("""
        {"type":"LOGIN","payload":{"username":"%s","password":"password"}}""".formatted(username));
    }

    @Test
    void shouldDeliverMessageToReceiver() throws Exception {
        try (TestClient anna = new TestClient(server.getPort());
             TestClient bartek = new TestClient(server.getPort())) {
            login(anna, "anna");
            login(bartek, "bartek");

            assertEquals("""
            {"type":"OK"}""", anna.send("""
            {"type":"SEND_MESSAGE","payload":{"to":"bartek","content":"hej"}}"""));

            assertEquals("""
            {"type":"NEW_MESSAGE","payload":{"from":"anna","content":"hej","sentAt":"2026-01-01T12:00:00Z"}}""", bartek.receive());
        }
    }

    @Test
    void shouldReturnErrorWhenReceiverDoesNotExist() throws Exception {
        try (TestClient anna = new TestClient(server.getPort())) {
            login(anna, "anna");

            assertEquals("""
            {"type":"ERROR","payload":"User not found"}""", anna.send("""
            {"type":"SEND_MESSAGE","payload":{"to":"bartek","content":"hej"}}"""));
        }
    }

    @Test
    void shouldAcceptMessageWhenReceiverIsOffline() throws Exception {
        try (TestClient anna = new TestClient(server.getPort())) {
            login(anna, "anna");
            anna.send("""
            {"type":"REGISTER","payload":{"username":"bartek","password":"password"}}""");

            assertEquals("""
            {"type":"OK"}""", anna.send("""
            {"type":"SEND_MESSAGE","payload":{"to":"bartek","content":"hej"}}"""));
        }
    }

    @Test
    void shouldRejectMessageWhenNotLoggedIn() throws Exception {
        try (TestClient client = new TestClient(server.getPort())) {
            assertEquals("""
            {"type":"ERROR","payload":"Not logged in"}""", client.send("""
            {"type":"SEND_MESSAGE","payload":{"to":"bartek","content":"hej"}}"""));
        }
    }

    @Test
    void shouldNotBlockSenderWhenReceiverStopsReading() throws Exception {
        try (TestClient anna = new TestClient(server.getPort());
             TestClient bartek = new TestClient(server.getPort())) {
            login(anna, "anna");
            login(bartek, "bartek");

            String message = """
        {"type":"SEND_MESSAGE","payload":{"to":"bartek","content":"%s"}}""".formatted("x".repeat(10_000));

            for (int i = 0; i < 1_000; i++) {
                assertEquals("""
                {"type":"OK"}""", anna.send(message));
            }
        }
    }

    @Test
    void shouldReturnConversationAfterReceiverLogsIn() throws Exception {
        try (TestClient anna = new TestClient(server.getPort());
             TestClient bartek = new TestClient(server.getPort())) {
            login(anna, "anna");
            bartek.send("""
            {"type":"REGISTER","payload":{"username":"bartek","password":"password"}}""");
            anna.send("""
            {"type":"SEND_MESSAGE","payload":{"to":"bartek","content":"hej"}}""");
            bartek.send("""
            {"type":"LOGIN","payload":{"username":"bartek","password":"password"}}""");

            assertEquals("""
            {"type":"OK","requestId":"5","payload":[{"from":"anna","content":"hej","sentAt":"2026-01-01T12:00:00Z"}]}""", bartek.send("""
            {"type":"GET_MESSAGES","requestId":"5","payload":{"with":"anna"}}"""));
        }
    }
}
