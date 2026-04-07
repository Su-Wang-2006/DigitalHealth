package shukangbao.ai.auth;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {

    @Autowired
    private UserService userService;

    @PostMapping("/register")
    public ApiResponse register(@Valid @RequestBody RegisterRequest request) {
        userService.register(request);
        return ApiResponse.success("Success", null);
    }

    @PostMapping("/login")
    public ApiResponse login(@Valid @RequestBody LoginRequest request) {
        String token = userService.login(request);
        if (token == null) {
            return ApiResponse.error(401, "Invalid phone or password");
        }
        return ApiResponse.authSuccess("Success", token);
    }

    @PostMapping("/logout")
    public ApiResponse logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization == null || authorization.isBlank() || !authorization.startsWith("Bearer ")) {
            throw new UnauthorizedException("Unauthorized");
        }

        userService.logout(authorization.substring("Bearer ".length()).trim());
        return ApiResponse.success("OK", null);
    }
}
