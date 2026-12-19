package io.github.karczykpp.chat;

import com.fasterxml.jackson.databind.JsonNode;

public record Request(String type, String requestId, JsonNode payload) {
}
