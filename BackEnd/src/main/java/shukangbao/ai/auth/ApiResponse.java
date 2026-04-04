package shukangbao.ai.auth;

public class ApiResponse {

    private int code;
    private String msg;
    private String message;
    private Object data;
    private String token;

    public ApiResponse() {
    }

    public ApiResponse(int code, String msg, Object data) {
        this.code = code;
        this.msg = msg;
        this.message = msg;
        this.data = data;
    }

    public static ApiResponse success(String msg, Object data) {
        return new ApiResponse(200, msg, data);
    }

    public static ApiResponse authSuccess(String msg, String token) {
        ApiResponse response = new ApiResponse(200, msg, token);
        response.setToken(token);
        return response;
    }

    public static ApiResponse error(int code, String msg) {
        return new ApiResponse(code, msg, null);
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
        this.message = msg;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
        if (this.msg == null) {
            this.msg = message;
        }
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
}
