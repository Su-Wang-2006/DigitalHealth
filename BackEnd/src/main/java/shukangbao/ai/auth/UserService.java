package shukangbao.ai.auth;

import org.mindrot.jbcrypt.BCrypt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import shukangbao.ai.database.User;
import shukangbao.ai.database.UserRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class UserService {

    private final ConcurrentMap<String, Integer> failedLoginCounts = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, LocalDateTime> loginLockUntil = new ConcurrentHashMap<>();

    @Autowired
    private UserRepository userRepository;

    @Value("${auth.token.ttl-hours:168}")
    private long tokenTtlHours;

    @Value("${auth.login.max-failures:5}")
    private int maxLoginFailures;

    @Value("${auth.login.lock-minutes:5}")
    private long loginLockMinutes;

    public void register(RegisterRequest request) {
        if (userRepository.findByPhone(request.getPhone()).isPresent()) {
            throw new IllegalArgumentException("Phone already registered");
        }

        User user = new User();
        user.setPhone(request.getPhone());
        user.setPassword(BCrypt.hashpw(request.getPassword(), BCrypt.gensalt()));

        String safePhone = request.getPhone().length() > 4
                ? request.getPhone().substring(request.getPhone().length() - 4)
                : "0000";
        user.setUsername("User" + safePhone);

        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("Phone already registered", e);
        }
    }

    public String login(LoginRequest request) {
        String phone = request.getPhone();
        ensureLoginAllowed(phone);

        Optional<User> userOpt = userRepository.findByPhone(phone);
        if (userOpt.isEmpty()) {
            recordLoginFailure(phone);
            return null;
        }

        User user = userOpt.get();
        if (!BCrypt.checkpw(request.getPassword(), user.getPassword())) {
            recordLoginFailure(phone);
            return null;
        }

        clearLoginFailures(phone);
        String rawToken = "TOKEN-" + UUID.randomUUID();
        user.setLastLoginAt(LocalDateTime.now());
        user.setAuthToken(hashToken(rawToken));
        user.setTokenIssuedAt(LocalDateTime.now());
        userRepository.save(user);
        return rawToken;
    }

    public Optional<User> findByToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }

        Optional<User> userOpt = userRepository.findByAuthToken(hashToken(token.trim()));
        if (userOpt.isEmpty()) {
            return Optional.empty();
        }

        User user = userOpt.get();
        if (isTokenExpired(user)) {
            user.setAuthToken(null);
            user.setTokenIssuedAt(null);
            userRepository.save(user);
            return Optional.empty();
        }

        return Optional.of(user);
    }

    public void logout(String token) {
        if (token == null || token.isBlank()) {
            return;
        }

        userRepository.findByAuthToken(hashToken(token.trim())).ifPresent(user -> {
            user.setAuthToken(null);
            user.setTokenIssuedAt(null);
            userRepository.save(user);
        });
    }

    private boolean isTokenExpired(User user) {
        LocalDateTime tokenIssuedAt = user.getTokenIssuedAt();
        if (tokenIssuedAt == null) {
            return true;
        }
        return Duration.between(tokenIssuedAt, LocalDateTime.now()).toHours() >= tokenTtlHours;
    }

    private void ensureLoginAllowed(String phone) {
        LocalDateTime lockedUntil = loginLockUntil.get(phone);
        if (lockedUntil == null) {
            return;
        }
        if (lockedUntil.isAfter(LocalDateTime.now())) {
            throw new UnauthorizedException("Login temporarily locked");
        }
        loginLockUntil.remove(phone);
        failedLoginCounts.remove(phone);
    }

    private void recordLoginFailure(String phone) {
        int count = failedLoginCounts.merge(phone, 1, Integer::sum);
        if (count >= maxLoginFailures) {
            loginLockUntil.put(phone, LocalDateTime.now().plusMinutes(loginLockMinutes));
            failedLoginCounts.remove(phone);
        }
    }

    private void clearLoginFailures(String phone) {
        failedLoginCounts.remove(phone);
        loginLockUntil.remove(phone);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(hashed.length * 2);
            for (byte value : hashed) {
                builder.append(String.format("%02x", value));
            }
            return builder.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to hash token", e);
        }
    }
}
