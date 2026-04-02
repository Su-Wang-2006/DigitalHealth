package shukangbao.ai.ocr;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Properties;
import org.json.JSONObject;

import shukangbao.ai.ReportType;

import java.util.logging.*;

public class ConfigManager {
	private static final Logger logger = MedicalReportProcessor.outPutLogger;
	
    // ################ 基础配置 ################
    public static String BAIDU_OCR_ACCESSTOKEN;
    public static String BAIDU_OCR_QUERYTOKEN;
    public static String KIMI_API_URL;
    public static String KIMI_API_KEY;
    public static String KIMI_MODEL;
    
    // ################ 提示词 ################
    public static String SYSTEM_PROMPT;
    public static String USER_PROMPT;
    
    // ################ 模板 ################
    public static HashMap<String, String> TEMPLATES = new HashMap<>();
    
    static {
        loadBaseConfig();
        loadPrompts();
        loadTemplates();
    }

    private static void loadBaseConfig() {
        try (InputStream is = getResourceStream("shukangbao/ai/ocr/resources/config.properties")) {
            Properties props = new Properties();
            props.load(is);
            
            BAIDU_OCR_ACCESSTOKEN = props.getProperty("baidu.ocr.accesstoken");
            BAIDU_OCR_QUERYTOKEN = props.getProperty("baidu.ocr.querytoken");
            KIMI_API_URL = props.getProperty("kimi.api.url");
            KIMI_API_KEY = props.getProperty("kimi.api.key");
            KIMI_MODEL = props.getProperty("kimi.model");
        } catch (Exception e) {
            logger.warning("ERROR CODE 5204: " + ResponseWrapper.STATUS_CODE_MAP.get("5204"));
        }
    }

    private static void loadPrompts() {
        try (InputStream is = getResourceStream("shukangbao/ai/ocr/resources/config.properties")) {
            Properties props = new Properties();
            props.load(is);
            
            SYSTEM_PROMPT = decodeUnicode(props.getProperty("system.prompt"));
            USER_PROMPT = decodeUnicode(props.getProperty("user.prompt"));
        } catch (IOException e) {
        		logger.warning("ERROR CODE 5205: " + ResponseWrapper.STATUS_CODE_MAP.get("5205"));
        }
    }

    private static void loadTemplates() {
        String[] reportTypes = ReportType.reportTypeList;
        
        for (String type : reportTypes) {
            String path = "shukangbao/ai/ocr/resources/templates/" + type + ".json";
            try (InputStream is = getResourceStream(path)) {
                String content = inputStreamToString(is);
                TEMPLATES.put(type, content);
            } catch (Exception e) {
            		logger.warning("ERROR CODE 5201: " + ResponseWrapper.STATUS_CODE_MAP.get("5201"));
            }
        }
    }

    // 辅助方法：处理Unicode转义字符
    private static String decodeUnicode(String str) {
        try {
            return new JSONObject().put("k", str).toString()
                     .replaceAll("^\\{\"k\":\"|\"}$", "")
                     .replace("\\\"", "\"");
        } catch (Exception e) {
            return str;
        }
    }

    private static InputStream getResourceStream(String path) {
        InputStream is = ConfigManager.class.getClassLoader()
                         .getResourceAsStream(path);
        if (is == null) {
        		logger.warning(ResponseWrapper.STATUS_CODE_MAP.get("5206") + ": " + path);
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
