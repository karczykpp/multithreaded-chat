package io.github.karczykpp.chat.server;

import io.github.karczykpp.chat.message.MessageRepository;
import io.github.karczykpp.chat.user.AuthService;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class ChatServer {
    private final int port;
    private final AuthService authService;
    private final MessageRepository messageRepository;

    private final SessionRegistry sessionRegistry = new SessionRegistry();

    private ServerSocket serverSocket;
    private volatile boolean running;

    public ChatServer(int port, AuthService authService, MessageRepository messageRepository) {
        this.port = port;
        this.authService = authService;
        this.messageRepository = messageRepository;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        new Thread(this::acceptClients).start();
    }

    private void acceptClients() {
        while (running) {
            try {
                Socket client = serverSocket.accept();
                Thread.startVirtualThread(new ClientSession(client, authService, sessionRegistry, messageRepository));
            } catch (IOException e) {
                if (running) {
                    System.out.println("Error accepting client: " + e.getMessage());
                }
            }
        }
    }

    public void stop() throws IOException {
        running = false;
        serverSocket.close();
    }

    public int getPort() {
        return serverSocket.getLocalPort();
    }
}
