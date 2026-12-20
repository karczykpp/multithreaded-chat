package io.github.karczykpp.chat.user;

import java.util.List;
import java.util.Optional;

public interface UserRepository {
    boolean save(User user);
    Optional<User> findByUsername(String username);
    List<String> findAllUsernames();
}
