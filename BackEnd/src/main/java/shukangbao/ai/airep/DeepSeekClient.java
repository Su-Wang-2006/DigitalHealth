package shukangbao.ai.airep;

import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import shukangbao.ai.Utils;
import shukangbao.ai.common.ResourceConfigSupport;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DeepSeekClient implements LLMClient {

    private static final Logger LOGGER = Logger.getLogger(DeepSeekClient.class.getName());
    private static final String CONFIG_PATH = "shukangbao/ai/airep/resources/config.properties";
    private static final int MAX_RETRIES = 3;
    private static final long RETRY_DELAY_MS = 10000;

    private static String url;
    private static String key;
    private static String initError;

    private final List<Message> historyMessages = new ArrayList<>();

    static {
        Properties properties = ResourceConfigSupport.loadProperties(CONFIG_PATH);
        url = ResourceConfigSupport.resolveSetting(
                properties,
                "DeepSeekUrl",
                "digitalhealth.airep.deepSeekUrl",
                "DIGITALHEALTH_AIREP_DEEPSEEK_URL",
                null
        );
        key = ResourceConfigSupport.resolveSetting(
                properties,
                "DeepSeekKey",
                "digitalhealth.airep.deepSeekKey",
                "DIGITALHEALTH_AIREP_DEEPSEEK_KEY",
                null
        );

        if (!ResourceConfigSupport.isNotBlank(url)) {
            initError = "缺少 DeepSeek 解读 URL 配置";
        } else if (!ResourceConfigSupport.isNotBlank(key)) {
            initError = "缺少 DeepSeek 解读 Key 配置";
        } else {
            try {
                new java.net.URL(url);
            } catch (java.net.MalformedURLException e) {
                initError = "DeepSeek 解读 URL 格式错误: " + e.getMessage();
            }
        }
    }

    public static boolean isReady() {
        return initError == null;
    }

    public static String getInitError() {
        return initError;
    }

    public void addMessageToHistory(Message message) {
        this.historyMessages.add(message);
    }

    public List<Message> getHistory() {
        return new ArrayList<>(this.historyMessages);
    }

    public void clearHistory() {
        this.historyMessages.clear();
    }

    public boolean appendRoleMessage(String role, String content) {
        for (int i = this.historyMessages.size() - 1; i >= 0; i--) {
            Message message = this.historyMessages.get(i);
            if (message.getRole().equals(role)) {
                message.setContent(message.getContent() + content);
                return true;
            }
        }
        return false;
    }

    public String sendRequest() {
        if (initError != null) {
            return buildResponse("5003", initError);
        }
        if (historyMessages.isEmpty()) {
            return buildResponse("4001", "消息列表为空");
        }

        int retryCount = 0;
        while (retryCount <= MAX_RETRIES) {
            try {
                if (retryCount > 0) {
                    Thread.sleep(RETRY_DELAY_MS);
                }
                return executeSingleRequest();
            } catch (Exception e) {
                String errorResponse = handleException(e);
                if (!shouldRetry(e, retryCount)) {
                    return errorResponse;
                }
            }
            retryCount++;
        }

        return buildResponse("5000", "所有重试均失败");
    }

    private String executeSingleRequest() throws Exception {
        RequestBody requestBody = RequestBodyFactory.DeepSeekRequestBodyJson(this.historyMessages);
        JSONObject requestBodyJson = requestBody.toJSONObject();
        String jsonString = requestBodyJson.toString();
        MediaType json = MediaType.parse("application/json; charset=utf-8");
        okhttp3.RequestBody okHttpBody = okhttp3.RequestBody.create(jsonString, json);

        Request request = new Request.Builder()
                .url(url)
                .post(okHttpBody)
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "application/json")
                .addHeader("Authorization", "Bearer " + key)
                .build();

        try (Response response = Utils.HTTP_CLIENT.newCall(request).execute()) {
            int statusCode = response.code();
            ResponseBody body = response.body();
            if (body == null) {
                throw new HttpStatusException(5002);
            }
            String responseBody = body.string();

            if (statusCode != 200) {
                throw new HttpStatusException(statusCode);
            }

            JSONObject responseJson = new JSONObject(responseBody);
            if (!responseJson.has("choices") || responseJson.isNull("choices")) {
                throw new HttpStatusException(5002);
            }

            JSONArray choices = responseJson.getJSONArray("choices");
            if (choices.isEmpty()) {
                throw new HttpStatusException(5002);
            }

            JSONObject choice = choices.getJSONObject(0);
            if (!choice.has("message") || choice.isNull("message")) {
                throw new HttpStatusException(5002);
            }

            String responseContent = choice.getJSONObject("message").optString("content", "");
            if (responseContent.isEmpty()) {
                throw new HttpStatusException(5002);
            }

            this.historyMessages.add(new Message("assistant", responseContent));
            return buildResponse("0000", responseContent);
        }
    }

    private String handleException(Exception e) {
        String errorCode = classifyException(e);
        return buildResponse(errorCode, e.getMessage());
    }

    private String classifyException(Exception e) {
        if (e instanceof InterruptedException) {
            Thread.currentThread().interrupt();
            return "9999";
        }
        if (e instanceof HttpStatusException httpStatusException) {
            return String.valueOf(httpStatusException.getStatusCode());
        }
        if (e instanceof SocketTimeoutException) {
            return "5004";
        }
        if (e instanceof IOException) {
            return "5001";
        }
        if (e instanceof JSONException) {
            return "4001";
        }
        return "5000";
    }

    private String buildResponse(String statusCode, String detail) {
        String baseMsg = ResponseWrapper.STATUS_CODE_MAP.get(statusCode);
        if (baseMsg == null) {
            baseMsg = "请求失败，状态码: " + statusCode;
        }

        String response;
        if ("0000".equals(statusCode)) {
            response = new ResponseWrapper("0000", baseMsg, detail).toString();
        } else {
            String fullMsg = (detail != null && !detail.isEmpty()) ? baseMsg + ": " + detail : baseMsg;
            response = new ResponseWrapper(statusCode, fullMsg).toString();
        }
        logResponse(statusCode, response);
        return response;
    }

    private boolean isRetryableError(String errorCode, int retryCount) {
        if (retryCount >= MAX_RETRIES) {
            return false;
        }
        return errorCode.equals("429")
                || errorCode.equals("500")
                || errorCode.equals("503")
                || errorCode.equals("5001")
                || errorCode.equals("5002")
                || errorCode.equals("5004")
                || errorCode.equals("5000");
    }

    private void logResponse(String statusCode, String jsonResponse) {
        try {
            if ("0000".equals(statusCode)) {
                LOGGER.info(jsonResponse);
            } else if (isRetryableError(statusCode, -1)) {
                LOGGER.warning(jsonResponse);
            } else {
                LOGGER.severe(jsonResponse);
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "记录响应日志失败: " + e.getMessage(), e);
        }
    }

    private boolean shouldRetry(Exception e, int retryCount) {
        String statusCode = classifyException(e);
        return isRetryableError(statusCode, retryCount);
    }

    @Override
    public JSONObject reportInterpret(JSONObject jsonReport, String reportType) {
        try {
            if (jsonReport == null) {
                return new JSONObject(buildResponse("4001", "输入报告为空"));
            }
            if (reportType == null || reportType.trim().isEmpty()) {
                return new JSONObject(buildResponse("4001", "报告类型为空"));
            }

            this.historyMessages.clear();
            String generateSystemPrompt = Prompt.generateSystemPrompt;
            if (generateSystemPrompt == null) {
                return new JSONObject(buildResponse("4001", "未找到解读系统提示词"));
            }

            String template = Prompt.templateHashMap.get(reportType);
            if (template == null) {
                return new JSONObject(buildResponse("4001", "未找到报告类型模板: " + reportType));
            }

            String structure = Prompt.structureHashMap.get(reportType);
            if (structure == null) {
                return new JSONObject(buildResponse("4001", "未找到报告结构模板: " + reportType));
            }

            String prompt = Prompt.generatePrompt;
            if (prompt == null) {
                return new JSONObject(buildResponse("4001", "解读提示词为空"));
            }

            this.historyMessages.add(new Message("system", generateSystemPrompt));
            String userContent = "医疗报告信息:" + jsonReport.toString()
                    + "\nJson式解读范式与要求:" + template
                    + "\n解读内容要求:" + prompt
                    + "\n输出json结构（严格遵守）:" + structure;
            this.historyMessages.add(new Message("user", userContent));

            return new JSONObject(sendRequest());
        } catch (Exception e) {
            return new JSONObject(buildResponse("5000", "reportInterpret 执行失败: " + e.getMessage()));
        }
    }

    @Override
    public JSONObject indicatorExtract(JSONObject jsonReport) {
        try {
            if (jsonReport == null) {
                return new JSONObject(buildResponse("4001", "输入报告为空"));
            }

            this.historyMessages.clear();
            String indicatorSystemPrompt = Prompt.indicatorSystemPrompt;
            if (indicatorSystemPrompt == null) {
                return new JSONObject(buildResponse("4001", "未找到指标提取系统提示词"));
            }

            String extractOutline = Prompt.extractOutline;
            String extractOutput = Prompt.extractOutput;
            if (extractOutline == null || extractOutput == null) {
                return new JSONObject(buildResponse("4001", "提取大纲或输出格式为空"));
            }

            this.historyMessages.add(new Message("system", indicatorSystemPrompt));
            String userContent = "医疗报告信息:" + jsonReport.toString()
                    + "\n提取指标大纲:" + extractOutline
                    + "\n提取规则:" + Prompt.indicatorPrompt
                    + "\n输出json结构（严格遵守）:" + extractOutput;
            this.historyMessages.add(new Message("user", userContent));

            return new JSONObject(sendRequest());
        } catch (Exception e) {
            return new JSONObject(buildResponse("5000", "indicatorExtract 执行失败: " + e.getMessage()));
        }
    }

    private static class HttpStatusException extends Exception {
        private final int statusCode;

        private HttpStatusException(int statusCode) {
            super("HTTP 错误: " + statusCode);
            this.statusCode = statusCode;
        }

        public int getStatusCode() {
            return statusCode;
        }
    }
}
