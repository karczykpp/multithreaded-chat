package io.github.karczykpp.chat.protocol;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class RequestTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void shouldDeserializeRequest() throws Exception {
        String json = """
                {"type":"PING","requestId":"1"}
                """;

        Request request = mapper.readValue(json, Request.class);

        assertEquals("PING", request.type());
        assertEquals("1", request.requestId());
    }
}
