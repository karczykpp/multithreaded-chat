package io.github.karczykpp.chat.message;

import io.github.karczykpp.chat.user.UserRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public class InMemoryMessageRepository implements MessageRepository {
    private record StoredMessage(String to, Message message) {
    }

    private final UserRepository users;
    private final List<StoredMessage> messages = new CopyOnWriteArrayList<>();

    public InMemoryMessageRepository(UserRepository users) {
        this.users = users;
    }

    @Override
    public Optional<Message> save(String from, String to, String content) {
        if (users.findByUsername(to).isEmpty()) {
            return Optional.empty();
        }
        Message message = new Message(from, content, Instant.parse("2026-01-01T12:00:00Z"));
        messages.add(new StoredMessage(to, message));
        return Optional.of(message);
    }

    @Override
    public List<Message> findConversation(String first, String second) {
        List<Message> conversation = new ArrayList<>();
        for (StoredMessage stored : messages) {
            Message message = stored.message();
            if ((message.from().equals(first) && stored.to().equals(second)) ||
                    (message.from().equals(second) && stored.to().equals(first))) {
                conversation.add(message);
            }
        }
        return conversation;
    }
}
