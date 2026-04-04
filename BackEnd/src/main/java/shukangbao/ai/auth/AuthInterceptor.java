package shukangbao.ai.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import shukangbao.ai.database.User;

import java.util.Optional;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final UserService userService;

    public AuthInterceptor(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || authorization.isBlank()) {
            throw new UnauthorizedException("请先登录");
        }

        if (!authorization.startsWith("Bearer ")) {
            throw new UnauthorizedException("登录凭证格式不正确");
        }

        String token = authorization.substring("Bearer ".length()).trim();
        Optional<User> userOpt = userService.findByToken(token);
        User user = userOpt.orElseThrow(() -> new UnauthorizedException("登录状态已失效，请重新登录"));

        request.setAttribute(AuthConstants.CURRENT_USER_ID_ATTR, user.getId());
        request.setAttribute(AuthConstants.CURRENT_USER_TOKEN_ATTR, token);
        return true;
    }
}
