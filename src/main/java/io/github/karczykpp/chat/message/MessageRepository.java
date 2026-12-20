package io.github.karczykpp.chat.message;

import java.util.List;

public interface MessageRepository {
    boolean save(String from, String to, String content);
    List<Message> findConversation(String first, String second);
}
