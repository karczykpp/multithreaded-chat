package io.github.karczykpp.chat;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class ChatServer {
    private final int port;

    private ServerSocket serverSocket;
    private volatile boolean running;

    public ChatServer(int port) {
        this.port = port;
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
                new Thread(new ClientSession(client)).start();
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
