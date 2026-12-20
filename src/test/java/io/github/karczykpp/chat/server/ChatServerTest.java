package io.github.karczykpp.chat.server;

import io.github.karczykpp.chat.user.InMemoryUserRepository;
import io.github.karczykpp.chat.user.UserRepository;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ChatServerTest {
    @Test
    void shouldRespondToPing() throws Exception {
        UserRepository users = new InMemoryUserRepository();
        ChatServer server = TestServer.create();
        server.start();
        try (Socket client = new Socket("localhost", server.getPort())) {
            PrintWriter out = new PrintWriter(client.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));

            out.println("""
                    {"type":"PING","requestId":"1"}""");

            assertEquals("""
                    {"type":"PONG","requestId":"1"}""", in.readLine());
        } finally {
            server.stop();
        }
    }

    @Test
    void shouldServeSecondClientWhileFirstIsConnected() throws Exception {
        UserRepository users = new InMemoryUserRepository();
        ChatServer server = TestServer.create();
        server.start();
        try (Socket first = new Socket("localhost", server.getPort());
             Socket second = new Socket("localhost", server.getPort())) {
            second.setSoTimeout(2000);
            BufferedReader in =  new BufferedReader(
                    new InputStreamReader(second.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(
                    new OutputStreamWriter(second.getOutputStream(),
                            StandardCharsets.UTF_8), true);

            out.println("""
                    {"type":"PING","requestId":"1"}""");

            assertEquals("""
                    {"type":"PONG","requestId":"1"}""", in.readLine());
        } finally {
            server.stop();
        }
    }
}
