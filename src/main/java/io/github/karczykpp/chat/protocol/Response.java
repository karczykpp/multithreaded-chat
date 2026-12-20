package io.github.karczykpp.chat.protocol;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record Response(String type, String requestId, Object payload) {
}
