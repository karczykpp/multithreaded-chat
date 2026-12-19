package io.github.karczykpp.chat;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ChatServerTest {
    @Test
    void shouldEchoMessage() throws Exception {
        ChatServer server = new ChatServer(0);
        server.start();
        try (Socket client = new Socket("localhost", server.getPort())) {
            PrintWriter out = new PrintWriter(client.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));

            out.println("hej");

            assertEquals("Echo: hej", in.readLine());
        } finally {
            server.stop();
        }
    }
}
