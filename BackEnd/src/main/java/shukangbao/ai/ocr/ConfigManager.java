package shukangbao.ai.ocr;

import shukangbao.ai.ReportType;
import shukangbao.ai.common.ResourceConfigSupport;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Properties;
import java.util.logging.Logger;

public class ConfigManager {

    private static final Logger LOGGER = MedicalReportProcessor.outPutLogger;
    private static final String CONFIG_PATH = "shukangbao/ai/ocr/resources/Config.properties";
    private static final String TEMPLATE_BASE_PATH = "shukangbao/ai/ocr/resources/templates/";

    public static String BAIDU_OCR_ACCESSTOKEN;
    public static String BAIDU_OCR_QUERYTOKEN;
    public static String KIMI_API_URL;
    public static String KIMI_API_KEY;
    public static String KIMI_MODEL;

    public static String SYSTEM_PROMPT;
    public static String USER_PROMPT;

    public static HashMap<String, String> TEMPLATES = new HashMap<>();

    private static String initError;

    static {
        loadBaseConfig();
        loadPrompts();
        loadTemplates();
        validate();
    }

    private ConfigManager() {
    }

    public static boolean isReady() {
        return initError == null;
    }

    public static String getInitError() {
        return initError;
    }

    private static void loadBaseConfig() {
        Properties props = ResourceConfigSupport.loadProperties(CONFIG_PATH);

        BAIDU_OCR_ACCESSTOKEN = ResourceConfigSupport.resolveSetting(
                props,
                "baidu.ocr.accesstoken",
                "digitalhealth.ocr.baiduAccessToken",
                "DIGITALHEALTH_OCR_BAIDU_ACCESS_TOKEN",
                null
        );
        BAIDU_OCR_QUERYTOKEN = ResourceConfigSupport.resolveSetting(
                props,
                "baidu.ocr.querytoken",
                "digitalhealth.ocr.baiduQueryToken",
                "DIGITALHEALTH_OCR_BAIDU_QUERY_TOKEN",
                null
        );
        KIMI_API_URL = ResourceConfigSupport.resolveSetting(
                props,
                "kimi.api.url",
                "digitalhealth.ocr.kimiApiUrl",
                "DIGITALHEALTH_OCR_KIMI_API_URL",
                "https://api.moonshot.cn/v1/chat/completions"
        );
        KIMI_API_KEY = ResourceConfigSupport.resolveSetting(
                props,
                "kimi.api.key",
                "digitalhealth.ocr.kimiApiKey",
                "DIGITALHEALTH_OCR_KIMI_API_KEY",
                null
        );
        KIMI_MODEL = ResourceConfigSupport.resolveSetting(
                props,
                "kimi.model",
                "digitalhealth.ocr.kimiModel",
                "DIGITALHEALTH_OCR_KIMI_MODEL",
                "moonshot-v1-32k"
        );
    }

    private static void loadPrompts() {
        Properties props = ResourceConfigSupport.loadProperties(CONFIG_PATH);
        SYSTEM_PROMPT = props.getProperty("system.prompt");
        USER_PROMPT = props.getProperty("user.prompt");
    }

    private static void loadTemplates() {
        for (String type : ReportType.reportTypeList) {
            String path = TEMPLATE_BASE_PATH + type + ".json";
            try (InputStream is = getResourceStream(path)) {
                if (is == null) {
                    continue;
                }
                String content = inputStreamToString(is);
                TEMPLATES.put(type, content);
            } catch (Exception exception) {
                LOGGER.warning("加载 OCR 模板失败: " + path);
            }
        }
    }

    private static void validate() {
        if (!ResourceConfigSupport.isNotBlank(BAIDU_OCR_ACCESSTOKEN)) {
            initError = "缺少百度 OCR access token 配置";
            return;
        }
        if (!ResourceConfigSupport.isNotBlank(BAIDU_OCR_QUERYTOKEN)) {
            initError = "缺少百度 OCR query token 配置";
            return;
        }
        if (!ResourceConfigSupport.isNotBlank(KIMI_API_URL)) {
            initError = "缺少 OCR Kimi API URL 配置";
            return;
        }
        if (!ResourceConfigSupport.isNotBlank(KIMI_API_KEY)) {
            initError = "缺少 OCR Kimi API Key 配置";
            return;
        }
        if (!ResourceConfigSupport.isNotBlank(SYSTEM_PROMPT) || !ResourceConfigSupport.isNotBlank(USER_PROMPT)) {
            initError = "OCR 提示词未完整加载";
            return;
        }
        if (TEMPLATES.isEmpty()) {
            initError = "OCR 模板未加载成功";
            return;
        }
        LOGGER.info("[ConfigManager] OCR 配置加载成功, templates=" + TEMPLATES.size());
    }

    public static boolean hasTemplate(String reportType) {
        return ResourceConfigSupport.isNotBlank(TEMPLATES.get(reportType));
    }

    private static InputStream getResourceStream(String path) {
        InputStream is = ResourceConfigSupport.open(path);
        if (is == null) {
            LOGGER.warning(ResponseWrapper.STATUS_CODE_MAP.get("5206") + ": " + path);
        }
        return is;
    }

    private static String inputStreamToString(InputStream is) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString();
    }
}
