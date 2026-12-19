package io.github.karczykpp.chat;

class TestServer {

    static ChatServer create() {
        UserRepository users = new InMemoryUserRepository();
        return new ChatServer(0, new AuthService(users), new InMemoryMessageRepository(users));
    }
}
