package shukangbao.ai.ocr;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONException;
import org.json.JSONObject;
import shukangbao.ai.Utils;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.logging.Logger;

public class ReportProcessor {

    private final String modelName;
    private final String apiUrl;
    private final String apiKey;
    private final OkHttpClient httpClient;
    private final Logger outPutLogger;
    private final JSONObject template;

    public ReportProcessor(String modelName, String apiUrl, String apiKey,
                           OkHttpClient httpClient, Logger outPutLogger, JSONObject template) {
        this.modelName = modelName;
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
        this.template = template;
        this.httpClient = httpClient;
        this.outPutLogger = outPutLogger;
    }

    private String systemPrompt() {
        return ConfigManager.SYSTEM_PROMPT + template.toString(2);
    }

    private String userPrompt(String filename, String ocrDataStr) {
        return String.format(ConfigManager.USER_PROMPT, filename, ocrDataStr);
    }

    public String process(JSONObject ocrData, String filename) {
        String ocrDataStr = ocrData.toString(2);
        String userPrompt = userPrompt(filename, ocrDataStr);

        try {
            JSONObject messages = new JSONObject()
                    .put("model", modelName)
                    .put("messages", new JSONObject[]{
                            new JSONObject().put("role", "system").put("content", systemPrompt()),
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
                if (!response.isSuccessful()) {
                    int statusCode = response.code();
                    String errorMsg = ResponseWrapper.STATUS_CODE_MAP.get("401") + ": " + statusCode;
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
        } catch (SocketTimeoutException e) {
            String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5301");
            String errorMsg = statusMessage + ": " + e.getMessage();
            outPutLogger.severe(errorMsg);
            return new ResponseWrapper("5301", errorMsg).toString();
        } catch (IOException e) {
            String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5302");
            String errorMsg = statusMessage + ": " + e.getMessage();
            outPutLogger.severe(errorMsg);
            return new ResponseWrapper("5302", errorMsg).toString();
        } catch (JSONException e) {
            String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5303");
            String errorMsg = statusMessage + ": " + e.getMessage();
            outPutLogger.severe(errorMsg);
            return new ResponseWrapper("5303", errorMsg).toString();
        } catch (Exception e) {
            String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("9999");
            String errorMsg = statusMessage + ": " + e.getMessage();
            outPutLogger.severe(errorMsg);
            return new ResponseWrapper("9999", errorMsg).toString();
        }
    }

    public static void main(String[] args) throws Exception {
        Logger logger = Logger.getLogger(ReportProcessor.class.getName());
        final OkHttpClient httpClient = Utils.HTTP_CLIENT;

        JSONObject testTemplate = new JSONObject()
                .put("patient_info", new JSONObject()
                        .put("required", true)
                        .put("fields", new String[]{"病历号", "姓名", "性别", "年龄"}))
                .put("diagnosis", new JSONObject()
                        .put("required", true));

        ReportProcessor processor = new ReportProcessor(
                ConfigManager.KIMI_MODEL,
                ConfigManager.KIMI_API_URL,
                ConfigManager.KIMI_API_KEY,
                httpClient,
                logger,
                testTemplate
        );

        JSONObject testOcrData = new JSONObject()
                .put("病历号", "2024001")
                .put("姓名", "张三")
                .put("性别", "男")
                .put("年龄", 45)
                .put("检查日期", "2024-03-15")
                .put("诊断结果", "冠状动脉轻度硬化");

        String result = processor.process(testOcrData, "test_report_2024.pdf");
        logger.info("处理结果:\n" + new JSONObject(result).toString(2));
    }
}
