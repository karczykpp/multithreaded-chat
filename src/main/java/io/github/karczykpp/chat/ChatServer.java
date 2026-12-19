package io.github.karczykpp.chat;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class ChatServer {
    private final int port;

    public ChatServer(int port) {
        this.port = port;
    }

    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Listening on port " + port);
            while (true) {
                Socket client = serverSocket.accept();
                ClientSession session = new ClientSession(client);
                new Thread(session).start();
            }
        }

    }
}
