package io.github.karczykpp.chat.message;

import io.github.karczykpp.chat.user.UserRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class InMemoryMessageRepository implements MessageRepository {
    private record StoredMessage(String from, String to, String content) {
    }

    private final UserRepository users;
    private final List<StoredMessage> messages = new CopyOnWriteArrayList<>();

    public InMemoryMessageRepository(UserRepository users) {
        this.users = users;
    }

    @Override
    public boolean save(String from, String to, String content) {
        if (users.findByUsername(to).isEmpty()) {
            return false;
        }
        messages.add(new StoredMessage(from, to, content));
        return true;
    }

    @Override
    public List<Message> findConversation(String first, String second) {
        List<Message> conversation = new ArrayList<>();
        for (StoredMessage message : messages) {
            if ((message.from().equals(first) && message.to().equals(second)) ||
                    (message.from().equals(second) && message.to().equals(first))) {
                conversation.add(new Message(message.from(), message.content()));
            }
        }
        return conversation;
    }
}
