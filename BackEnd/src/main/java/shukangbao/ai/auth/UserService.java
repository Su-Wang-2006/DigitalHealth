package shukangbao.ai.auth;

import org.mindrot.jbcrypt.BCrypt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import shukangbao.ai.database.User;
import shukangbao.ai.database.UserRepository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    public void register(RegisterRequest request) {
        if (userRepository.findByPhone(request.getPhone()).isPresent()) {
            throw new IllegalArgumentException("该手机号已注册");
        }

        User user = new User();
        user.setPhone(request.getPhone());

        String hashedPassword = BCrypt.hashpw(request.getPassword(), BCrypt.gensalt());
        user.setPassword(hashedPassword);

        String safePhone = request.getPhone().length() > 4
                ? request.getPhone().substring(request.getPhone().length() - 4)
                : "0000";
        user.setUsername("用户" + safePhone);

        userRepository.save(user);
    }

    public String login(LoginRequest request) {
        Optional<User> userOpt = userRepository.findByPhone(request.getPhone());
        if (userOpt.isEmpty()) {
            return null;
        }

        User user = userOpt.get();
        if (!BCrypt.checkpw(request.getPassword(), user.getPassword())) {
            return null;
        }

        user.setLastLoginAt(LocalDateTime.now());
        user.setAuthToken("TOKEN-" + UUID.randomUUID());
        user.setTokenIssuedAt(LocalDateTime.now());
        userRepository.save(user);
        return user.getAuthToken();
    }

    public Optional<User> findByToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByAuthToken(token.trim());
    }
}
