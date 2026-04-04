package shukangbao.ai.aiprof;

import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONObject;
import shukangbao.ai.Utils;
import shukangbao.ai.common.ResourceConfigSupport;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AIProcessor {
    private static final String CONFIG_PATH = "shukangbao/ai/aiprof/resources/ai_config.properties";
    private static final String VALID_ORGANS_PATH = "shukangbao/ai/aiprof/resources/valid_organs.txt";

    private static final Logger LOGGER = Logger.getLogger(AIProcessor.class.getName());
    private static final Properties config = new Properties();
    private static String apiKey;
    private static String apiUrl;
    private static String initError;

    private static final List<String> VALID_ORGANS = new ArrayList<>();

    static {
        try (InputStream input = ResourceConfigSupport.open(CONFIG_PATH)) {
            if (input == null) {
                initError = ResponseCodes.getMessage(ResponseCodes.E5003);
                LOGGER.severe(initError);
            } else {
                config.load(input);
                apiKey = ResourceConfigSupport.resolveSetting(
                        config,
                        "api.key",
                        "digitalhealth.aiprof.deepSeekKey",
                        "DIGITALHEALTH_AIPROF_DEEPSEEK_KEY",
                        config.getProperty("api.key")
                );
                apiUrl = ResourceConfigSupport.resolveSetting(
                        config,
                        "api.url",
                        "digitalhealth.aiprof.deepSeekUrl",
                        "DIGITALHEALTH_AIPROF_DEEPSEEK_URL",
                        config.getProperty("api.url")
                );
                if (!ResourceConfigSupport.isNotBlank(apiKey) || "YOUR_DEEPSEEK_API_KEY".equals(apiKey)) {
                    initError = ResponseCodes.getMessage(ResponseCodes.E5004);
                    LOGGER.severe(initError);
                } else if (!ResourceConfigSupport.isNotBlank(apiUrl)) {
                    initError = "未配置画像 AI API URL";
                    LOGGER.severe(initError);
                }
            }
        } catch (Exception ex) {
            initError = ResponseCodes.getMessage(ResponseCodes.E5002);
            LOGGER.log(Level.SEVERE, initError, ex);
        }

        try (InputStream input = ResourceConfigSupport.open(VALID_ORGANS_PATH)) {
            if (input == null) {
                if (initError == null) {
                    initError = ResponseCodes.getMessage(ResponseCodes.E5006);
                }
                LOGGER.severe(ResponseCodes.getMessage(ResponseCodes.E5006));
            } else {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (!line.trim().isEmpty()) {
                            VALID_ORGANS.add(line.trim());
                        }
                    }
                }
                LOGGER.info(ResponseCodes.getFormattedMessage(ResponseCodes.I1004, VALID_ORGANS.size()));
            }
        } catch (Exception ex) {
            if (initError == null) {
                initError = ResponseCodes.getMessage(ResponseCodes.E5007);
            }
            LOGGER.log(Level.SEVERE, ResponseCodes.getMessage(ResponseCodes.E5007), ex);
        }
    }

    private AIProcessor() {
    }

    public static boolean isReady() {
        return initError == null;
    }

    public static String getInitError() {
        return initError;
    }

    public static void process(JSONObject jsonData, String reportType, List<LabelResult> organMap) {
        if (!isReady()) {
            LOGGER.severe("画像 AI 未就绪: " + initError);
            return;
        }

        LOGGER.info(ResponseCodes.getFormattedMessage(ResponseCodes.I1001, reportType));

        JSONObject wrappedResult = getAiAnalysis(jsonData, reportType);
        if (ResponseCodes.SUCCESS.equals(wrappedResult.getString("code"))) {
            JSONObject aiResult = wrappedResult.getJSONObject("data");
            if (aiResult != null && aiResult.has("main_organs")) {
                JSONArray organs = aiResult.getJSONArray("main_organs");
                for (int i = 0; i < organs.length(); i++) {
                    String organ = organs.getString(i);
                    LabelResult res = new LabelResult();
                    res.time = OrganLabel.reportTime;
                    res.organ = organ;
                    res.subrep.put(reportType, jsonData);
                    organMap.add(res);
                }
            }
        } else {
            LOGGER.warning(ResponseCodes.getFormattedMessage(ResponseCodes.W4001, wrappedResult.getString("msg")));
        }
    }

    private static JSONObject getAiAnalysis(JSONObject reportJson, String reportType) {
        if (reportJson == null || reportJson.isEmpty()) {
            return ResponseCodes.buildResponse(ResponseCodes.W4010, null);
        }

        String promptTemplate = config.getProperty("prompt.common");
        String organListString = String.join(", ", VALID_ORGANS);
        String systemPrompt = String.format(promptTemplate, organListString);

        try {
            Request request = buildApiRequest(systemPrompt, reportJson.toString(4));
            LOGGER.info(ResponseCodes.getMessage(ResponseCodes.I1002));

            try (Response response = Utils.HTTP_CLIENT.newCall(request).execute()) {
                if (!response.isSuccessful() || response.body() == null) {
                    String errorBody = response.body() != null ? response.body().string() : "null";
                    LOGGER.severe(ResponseCodes.getFormattedMessage(
                            ResponseCodes.E5001,
                            response.code(),
                            response.message(),
                            errorBody
                    ));
                    return ResponseCodes.buildResponse(ResponseCodes.E5010, null);
                }

                String responseBody = response.body().string();
                JSONObject responseJson = new JSONObject(responseBody);

                if (responseJson.has("choices") && responseJson.getJSONArray("choices").length() > 0) {
                    String content = responseJson.getJSONArray("choices")
                            .getJSONObject(0)
                            .getJSONObject("message")
                            .getString("content");
                    LOGGER.info(ResponseCodes.getMessage(ResponseCodes.I1003));
                    return ResponseCodes.buildResponse(ResponseCodes.SUCCESS, new JSONObject(content));
                } else {
                    return ResponseCodes.buildResponse(ResponseCodes.E5010, null);
                }
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, ResponseCodes.getMessage(ResponseCodes.E5005), e);
            return ResponseCodes.buildResponse(ResponseCodes.E5010, null);
        }
    }

    private static Request buildApiRequest(String systemPrompt, String userPromptContent) {
        JSONObject systemMessage = new JSONObject().put("role", "system").put("content", systemPrompt);
        JSONObject userMessage = new JSONObject().put("role", "user").put("content", userPromptContent);
        JSONArray messages = new JSONArray().put(systemMessage).put(userMessage);

        JSONObject requestPayload = new JSONObject()
                .put("model", "deepseek-chat")
                .put("messages", messages)
                .put("temperature", 0)
                .put("max_tokens", 1024)
                .put("response_format", new JSONObject().put("type", "json_object"));

        RequestBody body = RequestBody.create(
                requestPayload.toString(),
                MediaType.get("application/json; charset=utf-8")
        );

        return new Request.Builder()
                .url(apiUrl)
                .post(body)
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("Content-Type", "application/json")
                .build();
    }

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
