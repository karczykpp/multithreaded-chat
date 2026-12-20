package io.github.karczykpp.chat.message;

import java.time.Instant;

public record Message(String from, String content, Instant sentAt) {
}
