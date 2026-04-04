package shukangbao.ai.airep;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.logging.Logger;

public class ResponseWrapper {

    private static final Logger LOGGER = Logger.getLogger(ResponseWrapper.class.getName());

    public static final HashMap<String, String> STATUS_CODE_MAP = new HashMap<>();

    static {
        STATUS_CODE_MAP.put("0000", "业务成功");

        STATUS_CODE_MAP.put("200", "响应成功");
        STATUS_CODE_MAP.put("400", "请求格式错误，请修改请求体");
        STATUS_CODE_MAP.put("401", "认证失败，请检查 API 密钥");
        STATUS_CODE_MAP.put("402", "余额不足，请充值");
        STATUS_CODE_MAP.put("422", "请求参数错误，请修正相关参数");
        STATUS_CODE_MAP.put("429", "请求速率达到上限");
        STATUS_CODE_MAP.put("500", "服务器内部错误，请稍后重试");
        STATUS_CODE_MAP.put("503", "服务器繁忙，请稍后重试");

        STATUS_CODE_MAP.put("4001", "数据格式错误，请检查请求内容");
        STATUS_CODE_MAP.put("5000", "请求失败");
        STATUS_CODE_MAP.put("5001", "网络连接失败，请检查网络连接");
        STATUS_CODE_MAP.put("5002", "API 响应内容为空或格式错误");
        STATUS_CODE_MAP.put("5003", "配置文件加载失败");
        STATUS_CODE_MAP.put("5004", "请求超时，请检查网络或稍后重试");

        STATUS_CODE_MAP.put("9999", "请求被中断");
    }

    private final String code;
    private final String msg;
    private final String data;

    public ResponseWrapper(String code, String msg, String data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public ResponseWrapper(String code, String msg) {
        this(code, msg, null);
    }

    public JSONObject toJsonObject() {
        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        map.put("code", this.code);
        map.put("msg", this.msg);
        if (this.data == null) {
            map.put("data", JSONObject.NULL);
        } else {
            try {
                map.put("data", new JSONObject(this.data));
            } catch (Exception e) {
                map.put("data", this.data);
            }
        }
        return new JSONObject(map);
    }

    @Override
    public String toString() {
        return toJsonObject().toString();
    }

    public static void main(String[] args) {
        ResponseWrapper rw = new ResponseWrapper("400", STATUS_CODE_MAP.get("400") + ": hhh");
        LOGGER.info(rw.toString());
    }
}
