package shukangbao.ai.aiprof;

import shukangbao.ai.Utils;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.json.JSONArray;
import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;


public class AIProcessor {

    // 日志记录器
    private static final Logger LOGGER = Logger.getLogger(AIProcessor.class.getName());
    // 用于存储从.properties文件加载的配置信息
    private static final Properties config = new Properties();
    private static String apiKey;
    private static String apiUrl;

    private static final List<String> VALID_ORGANS = new ArrayList<>();

    /**
     * 静态初始化代码块。
     * 在类被加载到JVM时自动执行一次，用于从classpath下的 `ai_config.properties` 文件加载配置。
     */
    static {
        // 确保InputStream在使用后关闭
        try (InputStream input = AIProcessor.class.getResourceAsStream("resources/ai_config.properties")) {
            if (input == null) {
                // 配置文件不存在
                LOGGER.severe(ResponseCodes.getMessage(ResponseCodes.E5003));
            } else {
                // 加载配置文件内容到config对象
                config.load(input);
                apiKey = config.getProperty("api.key");
                apiUrl = config.getProperty("api.url");
                // 确保API配置
                if (apiKey == null || apiKey.isEmpty() || "YOUR_DEEPSEEK_API_KEY".equals(apiKey)) {
                    LOGGER.severe(ResponseCodes.getMessage(ResponseCodes.E5004));
                }
            }
        } catch (Exception ex) {
            // 捕获异常
            LOGGER.log(Level.SEVERE, ResponseCodes.getMessage(ResponseCodes.E5002), ex);
        }
        // 加载100个器官名称列表
        try (InputStream input = AIProcessor.class.getResourceAsStream("resources/valid_organs.txt");
                BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {

            if (input == null) {
                LOGGER.severe(ResponseCodes.getMessage(ResponseCodes.E5006));
            } else {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.trim().isEmpty()) {
                        VALID_ORGANS.add(line.trim());
                    }
                }
                LOGGER.info(ResponseCodes.getFormattedMessage(ResponseCodes.I1004, VALID_ORGANS.size()));
            }
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, ResponseCodes.getMessage(ResponseCodes.E5007), ex);
        }
    }

    /**
     * 全局共享的OkHttpClient实例
     * 设置为static final以保证在整个应用中只创建一个实例
     */

    /**
     * AI处理流程的公共入口方法。
     * 
     * @param jsonData   从文件读取的包含原始报告内容的JSONObject。
     * @param reportType
     * @param organMap   用于接收AI分析出的Result对象列表，会直接修改这个传入的List
     */
    public static void process(JSONObject jsonData, String reportType, List<LabelResult> organMap) {
        LOGGER.info(ResponseCodes.getFormattedMessage(ResponseCodes.I1001, reportType));

        // 调用getAiAnalysis执行API交互并获取结果
        JSONObject wrappedResult = getAiAnalysis(jsonData, reportType);
        // 检查状态码，判断AI调用是否成功
        if (ResponseCodes.SUCCESS.equals(wrappedResult.getString("code"))) {
            // 若成功，取出AI返回的数据
            JSONObject aiResult = wrappedResult.getJSONObject("data");
            // 确保AI返回的数据有效且包含需要的字段
            if (aiResult != null && aiResult.has("main_organs")) {
                JSONArray organs = aiResult.getJSONArray("main_organs");
                // 遍历AI返回的器官列表
                for (int i = 0; i < organs.length(); i++) {
                    String organ = organs.getString(i);
                    // 为每个器官创建一个Result对象
                    LabelResult res = new LabelResult();
                    res.time = OrganLabel.reportTime;
                    res.organ = organ;
                    // 将整份报告数据作为该器官的子报告，供HealthAnalyzer分析
                    res.subrep.put(reportType, jsonData);
                    // 把创建好的Result对象添加到传入的organMap列表中
                    organMap.add(res);
                }
            }
        } else {
            LOGGER.warning(ResponseCodes.getFormattedMessage(ResponseCodes.W4001, wrappedResult.getString("msg")));
        }
    }

    /**
     * API调用和响应解析
     * 
     * @param reportJson 待分析的报告JSON对象。
     * @param reportType
     * @return 一个被{@link ResponseCodes}包装过的JSONObject，其中包含了处理状态码(code)、消息(msg)和真实数据(data)。
     */
    private static JSONObject getAiAnalysis(JSONObject reportJson, String reportType) {
        if (reportJson == null || reportJson.isEmpty()) {
            return ResponseCodes.buildResponse(ResponseCodes.W4010, null);
        }
        // 获取prompt模板
        String promptTemplate = config.getProperty("prompt.common");
        // 将器官列表格式化为逗号分隔的string
        String organListString = String.join(", ", VALID_ORGANS);
        // 器官列表填充到prompt模板的%s位置
        String systemPrompt = String.format(promptTemplate, organListString);

        try {
            // 构造HTTP请求
            Request request = buildApiRequest(systemPrompt, reportJson.toString(4));

            LOGGER.info(ResponseCodes.getMessage(ResponseCodes.I1002));

            // Response在使用后自动关闭
            try (Response response = Utils.HTTP_CLIENT.newCall(request).execute()) {
                // 检查网络请求
                if (!response.isSuccessful() || response.body() == null) {
                    String errorBody = response.body() != null ? response.body().string() : "null";
                    LOGGER.severe(ResponseCodes.getFormattedMessage(ResponseCodes.E5001, response.code(),
                            response.message(), errorBody));
                    return ResponseCodes.buildResponse(ResponseCodes.E5010, null);
                }
                // 读取并解析响应体
                String responseBody = response.body().string();
                JSONObject responseJson = new JSONObject(responseBody);

                // 检查API成功返回否
                if (responseJson.has("choices") && responseJson.getJSONArray("choices").length() > 0) {
                    // 从JSON中提取出AI返回的内容
                    String content = responseJson.getJSONArray("choices").getJSONObject(0).getJSONObject("message")
                            .getString("content");
                    LOGGER.severe("【调试信息】AI返回的原始content是: >>>" + content + "<<<");
                    LOGGER.info(ResponseCodes.getMessage(ResponseCodes.I1003));
                    // data部分是AI返回的JSON内容
                    return ResponseCodes.buildResponse(ResponseCodes.SUCCESS, new JSONObject(content));
                } else {
                    return ResponseCodes.buildResponse(ResponseCodes.E5010, null);
                }
            }
        } catch (Exception e) {
            // 捕获所有可能的异常
            LOGGER.log(Level.SEVERE, ResponseCodes.getMessage(ResponseCodes.E5005), e);
            return ResponseCodes.buildResponse(ResponseCodes.E5010, null);
        }
    }

    /**
     * 负责构建发送给DeepSeek API的HTTP请求对象。
     * 
     * @param systemPrompt      系统指令字符串。
     * @param userPromptContent 完整的报告JSON字符串。
     * @return 一个配置完成的、可以被OkHttpClient执行的 {@link Request} 对象。
     */
    private static Request buildApiRequest(String systemPrompt, String userPromptContent) {
        // 构建system和user两条消息
        JSONObject systemMessage = new JSONObject().put("role", "system").put("content", systemPrompt);
        JSONObject userMessage = new JSONObject().put("role", "user").put("content", userPromptContent);
        JSONArray messages = new JSONArray().put(systemMessage).put(userMessage);

        // 构建请求的JSON负载 (Payload)
        JSONObject requestPayload = new JSONObject()
                .put("model", "deepseek-chat")
                .put("messages", messages)
                .put("temperature", 0) // temperature设置为0
                .put("max_tokens", 1024)
                .put("response_format", new JSONObject().put("type", "json_object")); // 强制要求AI返回JSON格式

        // 将JSON负载转换为OkHttp的RequestBody
        RequestBody body = RequestBody.create(requestPayload.toString(),
                MediaType.get("application/json; charset=utf-8"));

        // 使用Builder模式构建最终的Request对象
        return new Request.Builder()
                .url(apiUrl) // 设置请求URL
                .post(body) // 设置为POST方法并附上请求体
                .addHeader("Authorization", "Bearer " + apiKey) // 添加认证头
                .addHeader("Content-Type", "application/json") // 添加内容类型头
                .build();
    }

    // 为analysis方法提供配置访问接口
    public static Properties getConfig() {
        return config;
    }

    public static String getApiKey() {
        return apiKey;
    }

    public static String getApiUrl() {
        return apiUrl;
    }
}