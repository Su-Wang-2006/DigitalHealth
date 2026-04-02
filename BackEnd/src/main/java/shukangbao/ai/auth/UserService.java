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

    /**
     * 注册逻辑
     */
    public void register(RegisterRequest request) {
        // 1. 查重
        if (userRepository.findByPhone(request.getPhone()).isPresent()) {
            throw new RuntimeException("该手机号已注册");
        }

        // 2. 创建用户
        User user = new User();
        user.setPhone(request.getPhone());

        // 3. 加密密码 (BCrypt)
        String hashedPassword = BCrypt.hashpw(request.getPassword(), BCrypt.gensalt());
        user.setPassword(hashedPassword);

        // 4. 生成默认用户名
        String safePhone = request.getPhone().length() > 4
                ? request.getPhone().substring(request.getPhone().length() - 4)
                : "0000";
        user.setUsername("用户" + safePhone);

        // 5. 保存
        userRepository.save(user);
    }

    /**
     * 登录逻辑
     */
    public String login(LoginRequest request) {
        Optional<User> userOpt = userRepository.findByPhone(request.getPhone());

        if (userOpt.isPresent()) {
            User user = userOpt.get();

            // 校验密码
            if (BCrypt.checkpw(request.getPassword(), user.getPassword())) {
                // 更新登录时间
                user.setLastLoginAt(LocalDateTime.now());
                userRepository.save(user);

                // 返回 Token
                return "TOKEN-" + UUID.randomUUID().toString();
            }
        }
        return null;
    }
}
