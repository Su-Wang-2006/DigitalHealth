package shukangbao.ai.ocr;

import org.json.JSONObject;
import org.json.JSONException;
import okhttp3.*;
import shukangbao.ai.Utils;

import java.util.concurrent.TimeUnit;
import java.util.logging.*;
import java.net.SocketTimeoutException;
import java.io.IOException;



public class ReportProcessor {
    
    private final String modelName;
    private final String apiUrl;
    private final String apiKey;
    private final OkHttpClient httpClient;
    private final Logger outPutLogger;
    private final JSONObject template;
    
    /**
     * 构造函数
     * 
     * @param MODEL_NAME  模型名称，来自ConfigManager的kimi.model
     * @param API_URL     API地址，来自ConfigManager的kimi.api.url
     * @param API_KEY     API密钥，来自ConfigManager的kimi.api.key
     * @param httpClient  配置好的HTTP客户端（复用连接池）
     * @param outPutLogger 日志记录器实例
     * @param TEMPLATE    JSON结构模板
     */
    public ReportProcessor(String MODEL_NAME, String API_URL, String API_KEY, 
                          OkHttpClient httpClient, Logger outPutLogger, JSONObject TEMPLATE) {
        this.modelName = MODEL_NAME;
        this.apiKey = API_KEY;
        this.apiUrl = API_URL;
        this.template = TEMPLATE;
        this.httpClient = httpClient;
        this.outPutLogger = outPutLogger;
    }
    
    private String SYSTEM_PROMPT() { 
        return ConfigManager.SYSTEM_PROMPT + template.toString(2);
    }
    
    
    private String  USER_PROMPT(String filename, String ocrDataStr) {
    		return String.format(ConfigManager.USER_PROMPT, filename , ocrDataStr);
    }
    
    /**
     * 主处理方法
     * 
     * @param ocrData   OCR识别结果的JSON对象（包含markdown等字段）
     * @param filename  原始文件名（用于prompt提示）
     * @return 结构化的JSON字符串（成功），或包含错误信息的ResponseWrapper（失败）
     */
    public String process(JSONObject ocrData, String filename) {
        String ocrDataStr = ocrData.toString(2);
        String userPrompt = USER_PROMPT(filename, ocrDataStr);

        try {
            JSONObject messages = new JSONObject()
                .put("model", modelName)
                .put("messages", new JSONObject[] {
                    new JSONObject().put("role", "system").put("content", SYSTEM_PROMPT()),
                    new JSONObject().put("role", "user").put("content", userPrompt)
                })
                .put("temperature", 0)
                .put("max_tokens", 8000)
                .put("response_format", new JSONObject().put("type", "json_object"));

            RequestBody body = RequestBody.create(
                messages.toString(),
                MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                .url(apiUrl)
                .post(body)
                .addHeader("Authorization", "Bearer " + apiKey)
                .build();

            try (Response response = httpClient.newCall(request).execute()) {
                // 处理HTTP状态码错误
                if (!response.isSuccessful()) {
                    int statusCode = response.code();
                    String errorMsg = ResponseWrapper.STATUS_CODE_MAP.get("401")+ ": " + statusCode;
                    outPutLogger.severe(errorMsg);
                    return new ResponseWrapper(String.valueOf(statusCode), errorMsg).toJsonString();
                }

                JSONObject responseJson = new JSONObject(response.body().string());
                String contentStr = responseJson.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");
                return new JSONObject(contentStr).toString();
            }
        } 
        catch (SocketTimeoutException e) {
            String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5301");
            String errorMsg = statusMessage +": " + e.getMessage();
            outPutLogger.severe(errorMsg);
            return new ResponseWrapper("5301", errorMsg).toString();
        }
        catch (IOException e) {
            String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5302");
            String errorMsg = statusMessage +": " + e.getMessage();
            outPutLogger.severe(errorMsg);
            return new ResponseWrapper("5302", errorMsg).toString();
        }
        catch (JSONException e) {
            String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5303");
            String errorMsg = statusMessage +": " + e.getMessage();
            outPutLogger.severe(errorMsg);
            return new ResponseWrapper("5303", errorMsg).toString();
        }
        catch (Exception e) {
            String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("9999");
            String errorMsg = statusMessage +": " + e.getMessage();
            outPutLogger.severe(errorMsg);
            return new ResponseWrapper("9999", errorMsg).toString();
        }
    }
    
    public static void main(String[] args) throws Exception {
        // 初始化基础配置
        Logger logger = Logger.getLogger(ReportProcessor.class.getName());
        final OkHttpClient httpClient = Utils.HTTP_CLIENT;
        

        // 创建测试用模板
        JSONObject testTemplate = new JSONObject()
            .put("patient_info", new JSONObject()
                .put("required", true)
                .put("fields", new String[]{"病历号", "姓名", "性别", "年龄"}))
            .put("diagnosis", new JSONObject()
                .put("required", true));

        // 测试参数配置 (需要替换为真实值)
        ReportProcessor processor = new ReportProcessor(
            ConfigManager.KIMI_MODEL,
            ConfigManager.KIMI_API_URL,
            ConfigManager.KIMI_API_KEY,
            httpClient,
            logger,
            testTemplate
        );

        // 模拟OCR输入数据
        JSONObject testOcrData = new JSONObject()
            .put("病历号", "2024001")
            .put("姓名", "张三")
            .put("性别", "男")
            .put("年龄", 45)
            .put("检查日期", "2024-03-15")
            .put("诊断结果", "冠状动脉轻度硬化");

        // 执行处理测试
        String result = processor.process(testOcrData, "test_report_2024.pdf");
        System.out.println("处理结果：\n" + new JSONObject(result).toString(2));
    }
}
