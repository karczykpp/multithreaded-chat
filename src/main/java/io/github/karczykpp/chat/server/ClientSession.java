package io.github.karczykpp.chat.server;

import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.github.karczykpp.chat.message.Message;
import io.github.karczykpp.chat.message.MessageRepository;
import io.github.karczykpp.chat.protocol.Request;
import io.github.karczykpp.chat.protocol.Response;
import io.github.karczykpp.chat.user.AuthService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.karczykpp.chat.user.UserStatus;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class ClientSession implements Runnable {
    private final Socket client;
    private final AuthService authService;
    private final SessionRegistry sessionRegistry;
    private final MessageRepository messageRepository;
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private final BlockingQueue<Response> outbox = new ArrayBlockingQueue<>(100);

    private String username;

    private PrintWriter out;

    public ClientSession(Socket client, AuthService authService, SessionRegistry sessionRegistry, MessageRepository messageRepository) {
        this.client = client;
        this.authService = authService;
        this.sessionRegistry = sessionRegistry;
        this.messageRepository = messageRepository;
    }

    @Override
    public void run() {
        Thread writer = Thread.ofVirtual().unstarted(this::writeMessages);
        try (client) {
            System.out.println("Client connected: " + client.getRemoteSocketAddress());
            BufferedReader in =  new BufferedReader(
                    new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(
                    new OutputStreamWriter(client.getOutputStream(),
                            StandardCharsets.UTF_8), true);
            writer.start();
            String line;
            while ((line = in.readLine()) != null) {
                send(handleSafely(line));
            }
            System.out.println("Client disconnected: " + client.getRemoteSocketAddress());
        } catch (IOException e) {
            System.out.println("Connection error: " + e.getMessage());
        } finally {
            writer.interrupt();
            if (username != null) {
                sessionRegistry.remove(username);
                notifyOthers(false);
            }
        }
    }

    private Response handleSafely(String line) throws IOException {
        try {
            return handle(line);
        } catch (IllegalStateException e) {
            System.out.println("Database error: " + e.getMessage());
            return new Response("ERROR", null, "Server error, try again later");
        }
    }

    private Response handle(String line) throws IOException {
        Request request;
        try {
            request = mapper.readValue(line, Request.class);
        } catch (JsonProcessingException e) {
            return new Response("ERROR", null, "Invalid JSON");
        }
        if (request == null || request.type() == null) {
            return new Response("ERROR", null, "Missing type");
        }
        return switch (request.type()) {
            case "REGISTER" -> register(request);
            case "LOGIN" -> login(request);
            case "SEND_MESSAGE" -> sendMessage(request);
            case "GET_MESSAGES" -> getMessages(request);
            case "GET_USERS" -> getUsers(request);
            case "PING" -> new Response("PONG", request.requestId(), null);
            default -> new Response("ERROR", request.requestId(), "Unknown command");
        };
    }

    private Response register(Request request) {
        String name = text(request, "username");
        String password = text(request, "password");
        if (name.isBlank() || password.isBlank()) {
            return new Response("ERROR", request.requestId(), "Username and password are required");
        }
        if (authService.register(name, password)) {
            return new Response("OK", request.requestId(), null);
        }
        return new Response("ERROR", request.requestId(), "Username is taken");
    }

    private Response login(Request request) {
        String name = text(request, "username");
        String password = text(request, "password");
        if (name.isBlank() || password.isBlank()) {
            return new Response("ERROR", request.requestId(), "Username and password are required");
        }

        if (username != null) {
            return new Response("ERROR", request.requestId(), "Already logged in");
        }
        if (!authService.login(name, password)) {
            return new Response("ERROR", request.requestId(), "Invalid username or password");
        }
        if (!sessionRegistry.add(name, this)) {
            return new Response("ERROR", request.requestId(), "User is already online");
        }
        username = name;
        notifyOthers(true);
        return new Response("OK", request.requestId(), null);

    }

    private Response sendMessage(Request request) throws IOException {
        if (username == null) {
            return new Response("ERROR", request.requestId(), "Not logged in");
        }

        String to = text(request, "to");
        String content = text(request, "content");

        if (to.isBlank() || content.isBlank()) {
            return new Response("ERROR", request.requestId(), "Receiver and content are required");
        }

        Optional<Message> message = messageRepository.save(username, to, content);
        if (message.isEmpty()) {
            return new Response("ERROR", request.requestId(), "User not found");
        }

        Optional<ClientSession> receiver = sessionRegistry.find(to);
        if (receiver.isPresent()) {
            receiver.get().send(new Response("NEW_MESSAGE", null, message.get()));
        }

        return new Response("OK", request.requestId(), null);
    }

    private Response getMessages(Request request) {
        if (username == null) {
            return new Response("ERROR", request.requestId(), "Not logged in");
        }

        String with = text(request, "with");
        if (with.isBlank()) {
            return new Response("ERROR", request.requestId(), "User is required");
        }

        List<Message> messages = messageRepository.findConversation(username, with);
        return new Response("OK", request.requestId(), messages);
    }

    private Response getUsers(Request request) {
        if (username == null) {
            return new Response("ERROR", request.requestId(), "Not logged in");
        }

        Set<String> online = sessionRegistry.getOnlineUsers();
        List<UserStatus> users = new ArrayList<>();
        for (String name : authService.getAllUsernames()) {
            if (!name.equals(username)) {
                users.add(new UserStatus(name, online.contains(name)));
            }
        }
        return new Response("OK", request.requestId(), users);
    }

    private void writeMessages() {
        try {
            while (true) {
                Response response = outbox.take();
                out.println(mapper.writeValueAsString(response));
            }
        } catch (InterruptedException e) {
        } catch (JsonProcessingException e) {
            System.out.println("Error sending message: " + e.getMessage());
        }
    }

    private void send(Response response) throws IOException {
        if (!outbox.offer(response)) {
            client.close();
        }
    }

    private String text(Request request, String field) {
        if (request.payload() == null) {
            return "";
        }
        return request.payload().path(field).asText();
    }

    private void notifyOthers(boolean online) {
        Response event = new Response("USER_STATUS", null, new UserStatus(username, online));
        for (ClientSession session : sessionRegistry.getSessions()) {
            if (session != this) {
                try {
                    session.send(event);
                } catch (IOException e) {
                    System.out.println("Cannot notify client: " + e.getMessage());
                }

            }
        }
    }
}
