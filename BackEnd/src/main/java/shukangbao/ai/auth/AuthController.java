package shukangbao.ai.auth;

import shukangbao.ai.database.User;
import shukangbao.ai.ocr.MedicalReportProcessor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin(origins = "*")
public class AuthController {

    @Autowired
    private UserService userService;

    // 注册接口
    @PostMapping("/register")
    public ApiResponse register(@RequestBody RegisterRequest request) {
        System.out.println(">>> 收到注册请求！手机号: " + request.getPhone());
        try {
            userService.register(request);
            return ApiResponse.success("注册成功", null);
        } catch (Exception e) {
            return ApiResponse.error(400, e.getMessage());
        }
    }

    // 登录接口
    @PostMapping("/login")
    public ApiResponse login(@RequestBody LoginRequest request) {
        System.out.println(">>> 收到登录请求！手机号: " + request.getPhone());
        String token = userService.login(request);

        if (token != null) {
            return ApiResponse.success("登录成功", token);
        } else {
            return ApiResponse.error(401, "手机号或密码错误");
        }
    }
}
