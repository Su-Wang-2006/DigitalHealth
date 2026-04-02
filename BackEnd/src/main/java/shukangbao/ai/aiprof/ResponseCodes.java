package shukangbao.ai.aiprof;

import java.util.HashMap;
import java.util.Map;

import org.json.JSONObject;

public class ResponseCodes {

    public static final String SUCCESS = "0000";
    // 约定: I=Info, W=Warning, E=Error
    public static final String E5010 = "E5010";
    public static final String W4010 = "W4010";
    public static final String I1001 = "I1001";
    public static final String I1002 = "I1002";
    public static final String I1003 = "I1003";
    public static final String W4001 = "W4001";
    public static final String E5001 = "E5001"; 
    public static final String E5002 = "E5002";
    public static final String E5003 = "E5003";
    public static final String E5004 = "E5004"; 
    public static final String E5005 = "E5005";
    public static final String I1004 = "I1004";
    public static final String E5006 = "E5006";
    public static final String E5007 = "E5007";
    public static final String I2001 = "I2001";
    public static final String E6001 = "E6001";
    public static final String E6002 = "E6002";
    public static final String I0001 = "I0001"; 
    public static final String I0002 = "I0002"; 
    public static final String E7001 = "E7001";
    public static final String E7002 = "E7002";

    private static final Map<String, String> messages = new HashMap<>();
    static {
        messages.put(SUCCESS, "操作成功");
        messages.put(E5010, "AI服务调用或解析失败");
        messages.put(W4010, "输入数据为空或无效");
        messages.put(I1001, "检测到[%s]报告，进入AI处理流程...");
        messages.put(I1002, "正在调用DeepSeek API进行分析...");
        messages.put(I1003, "DeepSeek分析成功完成。");
        messages.put(W4001, "AI处理器执行失败: %s");
        messages.put(E5001, "API请求失败: %d %s | 响应体: %s");
        messages.put(E5002, "加载AI配置时出错");
        messages.put(E5003, "关键错误: 无法在 resources 文件夹中找到 ai_config.properties 文件！");
        messages.put(E5004, "关键错误: ai_config.properties 文件中的 api.key 未配置或为空！");
        messages.put(E5005, "AI服务调用或解析失败");
        messages.put(I1004, "成功加载 %d 个合法器官名称。");
        messages.put(E5006, "关键错误: 无法在 resources 文件夹中找到 valid_organs.txt 文件！");
        messages.put(E5007, "加载 valid_organs.txt 文件时出错");
        messages.put(I2001, "正在为器官 [%s] 生成综合分析报告...");
        messages.put(E6001, "获取AI总结时API请求失败: %d %s");
        messages.put(E6002, "获取AI总结时发生异常");
        messages.put(I0001, "开始执行第二阶段：生成综合健康分析报告");
        messages.put(I0002, "最终综合分析报告生成完毕");
        messages.put(E7001, "指标名称映射失败");
        messages.put(E7002, "相关器官检索失败");
    }

    public static String getMessage(String key) {
        return messages.getOrDefault(key, "未知的状态或消息键。");
    }
    
    public static String getFormattedMessage(String key, Object... args) {
        String template = messages.getOrDefault(key, "未知消息模板。");
        return String.format(template, args);
    }

    public static JSONObject buildResponse(String code, Object data) {
        JSONObject response = new JSONObject();
        response.put("code", code);
        response.put("msg", getMessage(code));
        response.put("data", data);
        return response;
    }
}