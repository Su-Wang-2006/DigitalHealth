package shukangbao.ai.ocr;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.logging.Logger;

public class ResponseWrapper {

    private static final Logger LOGGER = Logger.getLogger(ResponseWrapper.class.getName());

    public static final HashMap<String, String> STATUS_CODE_MAP = new HashMap<>();

    static {
        STATUS_CODE_MAP.put("0000", "操作成功");

        STATUS_CODE_MAP.put("400", "请求格式错误");
        STATUS_CODE_MAP.put("401", "API 认证失败");
        STATUS_CODE_MAP.put("402", "服务额度不足");
        STATUS_CODE_MAP.put("404", "资源未找到");
        STATUS_CODE_MAP.put("429", "请求频率超限");
        STATUS_CODE_MAP.put("500", "服务器内部错误");

        STATUS_CODE_MAP.put("5001", "URL 异常");
        STATUS_CODE_MAP.put("5002", "OCR 文件下载失败");
        STATUS_CODE_MAP.put("5003", "OCR 解析超时");
        STATUS_CODE_MAP.put("5004", "不支持的文档类型");
        STATUS_CODE_MAP.put("5005", "OCR 任务创建失败");
        STATUS_CODE_MAP.put("5006", "OCR 结果查询失败");

        STATUS_CODE_MAP.put("5101", "文件读取失败");

        STATUS_CODE_MAP.put("5201", "模板加载失败");
        STATUS_CODE_MAP.put("5202", "转换为 JSON 失败");
        STATUS_CODE_MAP.put("5203", "模板为空");
        STATUS_CODE_MAP.put("5204", "基础配置加载失败");
        STATUS_CODE_MAP.put("5205", "提示词加载失败");
        STATUS_CODE_MAP.put("5206", "资源文件不存在");

        STATUS_CODE_MAP.put("5301", "API 响应超时");
        STATUS_CODE_MAP.put("5302", "网络连接异常");
        STATUS_CODE_MAP.put("5303", "响应数据格式错误");

        STATUS_CODE_MAP.put("9999", "未知系统异常");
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

    public String toString1() {
        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        map.put("code", this.code);
        map.put("msg", this.msg);
        map.put("data", this.data == null ? JSONObject.NULL : this.data);
        return new JSONObject(map).toString();
    }

    @Override
    public String toString() {
        return new JSONObject()
                .put("code", code)
                .put("msg", msg)
                .put("data", data == null ? JSONObject.NULL : data)
                .toString();
    }

    public String toJsonString() {
        return new JSONObject()
                .put("code", code)
                .put("msg", msg)
                .toString();
    }

    public static void main(String[] args) {
        ResponseWrapper rw = new ResponseWrapper("400", STATUS_CODE_MAP.get("400") + ": hhh");
        LOGGER.info(rw.toString());
    }
}
