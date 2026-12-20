package io.github.karczykpp.chat.server;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

class TestClient implements AutoCloseable {

    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;

    TestClient(int port) throws IOException {
        socket = new Socket("localhost", port);
        socket.setSoTimeout(2000);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    String send(String json) throws IOException {
        out.println(json);
        return receive();
    }

    String receive() throws IOException {
        String line = in.readLine();
        while (line != null && line.contains("USER_STATUS")) {
            line = in.readLine();
        }
        return line;
    }

    String receiveStatus() throws IOException {
        return in.readLine();
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
