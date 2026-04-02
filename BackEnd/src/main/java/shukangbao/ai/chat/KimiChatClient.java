package shukangbao.ai.chat;

import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.json.JSONArray;
import org.json.JSONObject;
import shukangbao.ai.Utils;

import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Kimi API 多轮对话客户端
 * 维护完整的消息历史，支持上下文注入，可用于 RAG 场景
 */
public class KimiChatClient {

    private static final Logger LOGGER = Logger.getLogger(KimiChatClient.class.getName());
    private static final int MAX_RETRIES = 2;
    private static final long RETRY_DELAY_MS = 3000;
    private static final MediaType JSON_TYPE = MediaType.parse("application/json; charset=utf-8");

    private final List<JSONObject> messages = new ArrayList<>();

    /**
     * 创建客户端并初始化 system prompt
     */
    public KimiChatClient() {
        JSONObject systemMsg = new JSONObject()
                .put("role", "system")
                .put("content", ChatConfig.SYSTEM_PROMPT);
        messages.add(systemMsg);
    }

    /**
     * 创建客户端并使用自定义 system prompt
     */
    public KimiChatClient(String customSystemPrompt) {
        JSONObject systemMsg = new JSONObject()
                .put("role", "system")
                .put("content", customSystemPrompt);
        messages.add(systemMsg);
    }

    /**
     * 注入上下文消息，可用于 RAG 检索结果或报告结构化数据
     *
     * @param role    消息角色，system / user / assistant
     * @param content 消息内容
     */
    public void injectContext(String role, String content) {
        messages.add(new JSONObject().put("role", role).put("content", content));
    }

    /**
     * 发送用户消息并获取 Kimi 回复
     *
     * @param userMessage 用户消息文本
     * @return Kimi 的回复文本，失败时返回错误描述
     */
    public String sendChat(String userMessage) {
        if (!ChatConfig.isReady()) {
            return "[错误] Chat 配置未就绪: " + ChatConfig.getInitError();
        }

        messages.add(new JSONObject().put("role", "user").put("content", userMessage));

        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            try {
                if (attempt > 0) {
                    Thread.sleep(RETRY_DELAY_MS);
                    LOGGER.info("[KimiChat] 第 " + attempt + " 次重试...");
                }

                String reply = executeRequest();
                messages.add(new JSONObject().put("role", "assistant").put("content", reply));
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

    /**
     * 执行单次 HTTP 请求
     */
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

    /**
     * 获取当前对话历史长度
     */
    public int getHistorySize() {
        return messages.size();
    }

    /**
     * 清空对话历史，保留 system prompt
     */
    public void clearHistory() {
        if (!messages.isEmpty()) {
            JSONObject systemMsg = messages.get(0);
            messages.clear();
            messages.add(systemMsg);
        }
    }

    /**
     * 可重试异常标记
     */
    private static class RetryableException extends Exception {
        public RetryableException(String message) {
            super(message);
        }
    }
}
