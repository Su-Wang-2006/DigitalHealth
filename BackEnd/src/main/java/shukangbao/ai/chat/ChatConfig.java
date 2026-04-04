package shukangbao.ai.chat;

import shukangbao.ai.common.ResourceConfigSupport;

import java.util.Properties;
import java.util.logging.Logger;

public class ChatConfig {

    private static final Logger LOGGER = Logger.getLogger(ChatConfig.class.getName());
    private static final String RESOURCE_PATH = "shukangbao/ai/chat/resources/config.properties";
    private static final String DEFAULT_SYSTEM_PROMPT =
            "你是一名专业、克制、易理解的健康问答助手。请优先基于用户提供的信息作答，不要夸大结论。";

    public static String KIMI_API_URL;
    public static String KIMI_API_KEY;
    public static String KIMI_MODEL;
    public static String SYSTEM_PROMPT;

    private static String initError;

    static {
        loadConfig();
    }

    private ChatConfig() {
    }

    private static void loadConfig() {
        try {
            Properties props = ResourceConfigSupport.loadProperties(RESOURCE_PATH);

            KIMI_API_URL = ResourceConfigSupport.resolveSetting(
                    props,
                    "kimi.chat.api.url",
                    "digitalhealth.chat.kimiApiUrl",
                    "DIGITALHEALTH_CHAT_KIMI_API_URL",
                    "https://api.moonshot.cn/v1/chat/completions"
            );
            KIMI_API_KEY = ResourceConfigSupport.resolveSetting(
                    props,
                    "kimi.chat.api.key",
                    "digitalhealth.chat.kimiApiKey",
                    "DIGITALHEALTH_CHAT_KIMI_API_KEY",
                    null
            );
            KIMI_MODEL = ResourceConfigSupport.resolveSetting(
                    props,
                    "kimi.chat.model",
                    "digitalhealth.chat.kimiModel",
                    "DIGITALHEALTH_CHAT_KIMI_MODEL",
                    "kimi-k2-0711-preview"
            );
            SYSTEM_PROMPT = ResourceConfigSupport.resolveSetting(
                    props,
                    "kimi.chat.system.prompt",
                    "digitalhealth.chat.systemPrompt",
                    "DIGITALHEALTH_CHAT_SYSTEM_PROMPT",
                    DEFAULT_SYSTEM_PROMPT
            );

            if (!ResourceConfigSupport.isNotBlank(KIMI_API_URL)) {
                initError = "缺少 Kimi 聊天 API URL 配置";
            } else if (!ResourceConfigSupport.isNotBlank(KIMI_API_KEY)) {
                initError = "缺少 Kimi 聊天 API Key 配置";
            }

            if (initError != null) {
                LOGGER.severe(initError);
            } else {
                LOGGER.info("[ChatConfig] 配置加载成功, model=" + KIMI_MODEL);
            }
        } catch (Exception e) {
            initError = "读取聊天配置失败: " + e.getMessage();
            LOGGER.severe(initError);
        }
    }

    public static String getInitError() {
        return initError;
    }

    public static boolean isReady() {
        return initError == null;
    }
}
