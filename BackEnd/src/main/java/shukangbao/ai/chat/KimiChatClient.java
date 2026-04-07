package shukangbao.ai.chat;

import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.json.JSONArray;
import org.json.JSONObject;
import shukangbao.ai.common.Utils;

import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class KimiChatClient {

    private static final Logger LOGGER = Logger.getLogger(KimiChatClient.class.getName());
    private static final int MAX_RETRIES = 2;
    private static final int MAX_HISTORY_MESSAGES = 24;
    private static final long RETRY_DELAY_MS = 3000;
    private static final MediaType JSON_TYPE = MediaType.parse("application/json; charset=utf-8");

    private final List<JSONObject> messages = new ArrayList<>();

    public KimiChatClient() {
        messages.add(new JSONObject().put("role", "system").put("content", ChatConfig.SYSTEM_PROMPT));
    }

    public KimiChatClient(String customSystemPrompt) {
        messages.add(new JSONObject().put("role", "system").put("content", customSystemPrompt));
    }

    public void injectContext(String role, String content) {
        messages.add(new JSONObject().put("role", role).put("content", content));
        trimHistoryIfNeeded();
    }

    public String sendChat(String userMessage) {
        if (!ChatConfig.isReady()) {
            return "[错误] Chat 配置未就绪: " + ChatConfig.getInitError();
        }

        messages.add(new JSONObject().put("role", "user").put("content", userMessage));
        trimHistoryIfNeeded();

        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            try {
                if (attempt > 0) {
                    Thread.sleep(RETRY_DELAY_MS);
                    LOGGER.info("[KimiChat] 第 " + attempt + " 次重试...");
                }

                String reply = executeRequest();
                messages.add(new JSONObject().put("role", "assistant").put("content", reply));
                trimHistoryIfNeeded();
                return reply;
            } catch (RetryableException e) {
                LOGGER.warning("[KimiChat] 可重试错误: " + e.getMessage());
                if (attempt == MAX_RETRIES) {
                    messages.remove(messages.size() - 1);
                    return "[错误] 请求失败，已重试 " + MAX_RETRIES + " 次: " + e.getMessage();
                }
            } catch (Exception e) {
                messages.remove(messages.size() - 1);
                LOGGER.log(Level.SEVERE, "[KimiChat] 不可重试错误", e);
                return "[错误] 请求失败: " + e.getMessage();
            }
        }

        messages.remove(messages.size() - 1);
        return "[错误] 所有重试均失败";
    }

    private String executeRequest() throws Exception {
        JSONObject payload = new JSONObject()
                .put("model", ChatConfig.KIMI_MODEL)
                .put("messages", new JSONArray(messages))
                .put("temperature", 0.7);

        RequestBody body = RequestBody.create(payload.toString(), JSON_TYPE);

        Request request = new Request.Builder()
                .url(ChatConfig.KIMI_API_URL)
                .post(body)
                .addHeader("Authorization", "Bearer " + ChatConfig.KIMI_API_KEY)
                .addHeader("Content-Type", "application/json")
                .build();

        try (Response response = Utils.HTTP_CLIENT.newCall(request).execute()) {
            int statusCode = response.code();
            ResponseBody responseBody = response.body();

            if (responseBody == null) {
                throw new RetryableException("响应体为空: HTTP " + statusCode);
            }

            String bodyStr = responseBody.string();

            if (statusCode == 429 || statusCode >= 500) {
                throw new RetryableException("HTTP " + statusCode + ": " + bodyStr);
            }

            if (!response.isSuccessful()) {
                throw new RuntimeException("HTTP " + statusCode + ": " + bodyStr);
            }

            JSONObject json = new JSONObject(bodyStr);
            JSONArray choices = json.optJSONArray("choices");
            if (choices == null || choices.isEmpty()) {
                throw new RetryableException("API 响应中没有 choices");
            }

            JSONObject firstChoice = choices.getJSONObject(0);
            String content = firstChoice.optJSONObject("message") != null
                    ? firstChoice.getJSONObject("message").optString("content", "")
                    : "";

            if (content.isEmpty()) {
                throw new RetryableException("API 返回的 content 为空");
            }

            return content;
        } catch (SocketTimeoutException e) {
            throw new RetryableException("请求超时: " + e.getMessage());
        }
    }

    public int getHistorySize() {
        return messages.size();
    }

    public void clearHistory() {
        if (!messages.isEmpty()) {
            JSONObject systemMsg = messages.get(0);
            messages.clear();
            messages.add(systemMsg);
        }
    }

    private void trimHistoryIfNeeded() {
        if (messages.size() <= MAX_HISTORY_MESSAGES) {
            return;
        }

        while (messages.size() > MAX_HISTORY_MESSAGES) {
            messages.remove(1);
        }
    }

    private static class RetryableException extends Exception {
        private RetryableException(String message) {
            super(message);
        }
    }
}
