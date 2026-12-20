package io.github.karczykpp.chat.server;

import io.github.karczykpp.chat.message.InMemoryMessageRepository;
import io.github.karczykpp.chat.user.AuthService;
import io.github.karczykpp.chat.user.InMemoryUserRepository;
import io.github.karczykpp.chat.user.UserRepository;

class TestServer {

    static ChatServer create() {
        UserRepository users = new InMemoryUserRepository();
        return new ChatServer(0, new AuthService(users), new InMemoryMessageRepository(users));
    }
}
