package shukangbao.ai.chat;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Chat配置管理
 */
public class ChatConfig {

    private static final Logger LOGGER = Logger.getLogger(ChatConfig.class.getName());

    public static String KIMI_API_URL;
    public static String KIMI_API_KEY;
    public static String KIMI_MODEL;
    public static String SYSTEM_PROMPT;

    private static String INIT_ERROR = null;

    static {
        loadConfig();
    }

    private static void loadConfig() {
        Properties props = new Properties();
        try (InputStream is = ChatConfig.class.getResourceAsStream("resources/config.properties")) {
            if (is == null) {
                INIT_ERROR = "找不到 chat/resources/config.properties";
                LOGGER.severe(INIT_ERROR);
                return;
            }
            props.load(is);

            KIMI_API_URL = props.getProperty("kimi.chat.api.url");
            KIMI_API_KEY = props.getProperty("kimi.chat.api.key");
            KIMI_MODEL = props.getProperty("kimi.chat.model", "kimi-k2-0711-preview");
            SYSTEM_PROMPT = props.getProperty("kimi.chat.system.prompt", "你是一个专业的医疗健康助手。");

            if (KIMI_API_URL == null || KIMI_API_URL.trim().isEmpty()) {
                INIT_ERROR = "配置缺少 kimi.chat.api.url";
            } else if (KIMI_API_KEY == null || KIMI_API_KEY.trim().isEmpty()) {
                INIT_ERROR = "配置缺少 kimi.chat.api.key";
            }

            if (INIT_ERROR != null) {
                LOGGER.severe(INIT_ERROR);
            } else {
                LOGGER.info("[ChatConfig] 配置加载成功, model=" + KIMI_MODEL);
            }

        } catch (IOException e) {
            INIT_ERROR = "chat 配置文件读取失败: " + e.getMessage();
            LOGGER.severe(INIT_ERROR);
        }
    }

    public static String getInitError() {
        return INIT_ERROR;
    }

    public static boolean isReady() {
        return INIT_ERROR == null;
    }
}