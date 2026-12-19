package io.github.karczykpp.chat;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientSession implements Runnable {
    private final Socket client;

    public ClientSession(Socket client) {
        this.client = client;
    }

    @Override
    public void run() {
        try (client) {
            System.out.println("Client connected: " + client.getRemoteSocketAddress());
            BufferedReader in =  new BufferedReader(
                    new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(
                    new OutputStreamWriter(client.getOutputStream(),
                            StandardCharsets.UTF_8), true);
            String line;
            while ((line = in.readLine()) != null) {
                System.out.println("Received: " + line);
                out.println("Echo: " + line);
            }
            System.out.println("Client disconnected: " + client.getRemoteSocketAddress());
        } catch (IOException e) {
            System.out.println("Connection error: " + e.getMessage());
        }
    }
}
