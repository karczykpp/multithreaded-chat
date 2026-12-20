package io.github.karczykpp.chat.user;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryUserRepository implements UserRepository {

    private final Map<String, User> users = new ConcurrentHashMap<>();

    @Override
    public boolean save(User user) {
        return users.putIfAbsent(user.username(), user) == null;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return Optional.ofNullable(users.get(username));
    }

    @Override
    public List<String> findAllUsernames() {
        return users.keySet().stream().sorted().toList();
    }
}
