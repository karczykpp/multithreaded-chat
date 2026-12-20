package io.github.karczykpp.chat.user;

import org.mindrot.jbcrypt.BCrypt;

import java.util.List;

public class AuthService {
    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public boolean register(String username, String password) {
        String hash = BCrypt.hashpw(password, BCrypt.gensalt());
        return userRepository.save(new User(username, hash));
    }

    public boolean login(String username, String password) {
        return userRepository.findByUsername(username)
                .map(user -> BCrypt.checkpw(password, user.passwordHash()))
                .orElse(false);
    }

    public List<String> getAllUsernames() {
        return userRepository.findAllUsernames();
    }
}
