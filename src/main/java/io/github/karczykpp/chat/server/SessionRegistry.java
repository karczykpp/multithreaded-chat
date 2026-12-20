package io.github.karczykpp.chat.server;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class SessionRegistry {

    private final Map<String, ClientSession> sessions = new ConcurrentHashMap<>();

    public boolean add(String username, ClientSession session) {
        return sessions.putIfAbsent(username, session) == null;
    }

    public void remove(String username) {
        sessions.remove(username);
    }

    public Optional<ClientSession> find(String username) {
        return Optional.ofNullable(sessions.get(username));
    }

    public Set<String> getOnlineUsers() {
        return Set.copyOf(sessions.keySet());
    }

    public List<ClientSession> getSessions() {
        return List.copyOf(sessions.values());
    }
}
