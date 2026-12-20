package io.github.karczykpp.chat.message;

import java.util.List;
import java.util.Optional;

public interface MessageRepository {
    Optional<Message> save (String from, String to, String content);
    List<Message> findConversation(String first, String second);
}
