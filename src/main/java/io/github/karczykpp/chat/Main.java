package io.github.karczykpp.chat;

import java.io.IOException;

public class Main {

    public static void main(String[] args) throws IOException {
        ChatServer server = new ChatServer(1100);
        server.start();
        server.stop();
    }
}
