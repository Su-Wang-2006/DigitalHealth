package shukangbao.ai.aiprof;

import shukangbao.ai.Utils;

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
import shukangbao.ai.Utils;

public class HealthAnalyzer {

    private static final Logger LOGGER = Logger.getLogger(HealthAnalyzer.class.getName());

    /**
     * 对已归类的器官数据列表进行综合健康分析。
     */
    public static JSONObject analysis(List<LabelResult> organResults) {
        JSONObject finalReport = new JSONObject();

        // 从AIProcessor的静态内存中获取
        Properties config = AIProcessor.getConfig();
        String apiKey = AIProcessor.getApiKey();
        String apiUrl = AIProcessor.getApiUrl();

        String systemPrompt = config.getProperty("prompt.summary");

        for (LabelResult result : organResults) {
            LOGGER.info(ResponseCodes.getFormattedMessage(ResponseCodes.I2001, result.organ));

            JSONObject userPromptJson = new JSONObject();
            userPromptJson.put("organ", result.organ);
            userPromptJson.put("time", result.time);
            userPromptJson.put("subrep", result.subrep);
            String userPromptContent = userPromptJson.toString(4);

            // 调试：打印 subrep 的 keys
            LOGGER.info("【调试】传给AI的subrep keys: " + result.subrep.keySet());

            JSONObject summaryJson = getSummaryFromAI(systemPrompt, userPromptContent, apiKey, apiUrl);

            if (summaryJson != null) {
                finalReport.put(result.organ, summaryJson);
            } else {
                finalReport.put(result.organ, new JSONObject().put("error", "Failed to generate summary."));
            }
        }
        return finalReport;
    }

    /**
     * 调用AI获取健康总结。
     */
    private static JSONObject getSummaryFromAI(String systemPrompt, String userPromptContent, String apiKey,
            String apiUrl) {
        JSONObject systemMessage = new JSONObject().put("role", "system").put("content", systemPrompt);
        JSONObject userMessage = new JSONObject().put("role", "user").put("content", userPromptContent);
        JSONArray messages = new JSONArray().put(systemMessage).put(userMessage);

        JSONObject requestPayload = new JSONObject()
                .put("model", "deepseek-reasoner")
                .put("messages", messages)
                .put("temperature", 0)
                .put("max_tokens", 4096) // 设置更长的max输出
                .put("response_format", new JSONObject().put("type", "json_object"));

        RequestBody body = RequestBody.create(requestPayload.toString(),
                MediaType.get("application/json; charset=utf-8"));

        Request request = new Request.Builder()
                .url(apiUrl)
                .post(body)
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("Content-Type", "application/json")
                .build();

        try (Response response = Utils.HTTP_CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                LOGGER.severe(
                        ResponseCodes.getFormattedMessage(ResponseCodes.E6001, response.code(), response.message()));
                return null;
            }
            String responseBody = response.body().string();
            JSONObject fullResponse = new JSONObject(responseBody);

            // 提取 choices[0].message.content
            JSONArray choices = fullResponse.optJSONArray("choices");
            if (choices == null || choices.isEmpty()) {
                LOGGER.severe("API响应中没有choices");
                return null;
            }
            JSONObject firstChoice = choices.getJSONObject(0);

            // 检查截断
            String finishReason = firstChoice.optString("finish_reason", "");
            if ("length".equals(finishReason)) {
                LOGGER.warning("API响应被截断(finish_reason=length)，content可能不完整");
            }

            String content = firstChoice.optJSONObject("message") != null
                    ? firstChoice.getJSONObject("message").optString("content", "")
                    : "";

            if (content.isEmpty()) {
                LOGGER.severe("API返回的content为空");
                return null;
            }

            return new JSONObject(content);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, ResponseCodes.getMessage(ResponseCodes.E6002), e);
            return null;
        }
    }
}