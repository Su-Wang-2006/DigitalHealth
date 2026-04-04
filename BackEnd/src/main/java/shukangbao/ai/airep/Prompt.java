package shukangbao.ai.airep;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Properties;
import java.util.logging.Logger;

import shukangbao.ai.ReportType;
import shukangbao.ai.Utils;

public class Prompt {

    private static final Logger LOGGER = Logger.getLogger(Prompt.class.getName());

    public static String generateSystemPrompt;
    public static String generatePrompt;
    public static String indicatorSystemPrompt;
    public static String indicatorPrompt;
    public static String extractOutline;
    public static String extractOutput;

    public static HashMap<String, String> structureHashMap = new HashMap<>();
    public static HashMap<String, String> templateHashMap = new HashMap<>();

    static {
        loadSystemPrompts();
        loadIndicatorPrompts();
        for (String reportType : ReportType.reportTypeList) {
            loadReportPrompts(reportType);
        }
    }

    private static void loadSystemPrompts() {
        try {
            Properties properties = new Properties();
            try (InputStream is = Prompt.class.getResourceAsStream("resources/prompts.properties")) {
                properties.load(is);
            }
            generateSystemPrompt = properties.getProperty("generateSystemPrompt");
            generatePrompt = properties.getProperty("generatePrompt");
            indicatorSystemPrompt = properties.getProperty("indicatorSystemPrompt");
            indicatorPrompt = properties.getProperty("indicatorPrompt");
        } catch (IOException e) {
            throw new RuntimeException("加载系统提示词失败", e);
        }
    }

    private static void loadIndicatorPrompts() {
        try (InputStream outlineStream = Prompt.class.getResourceAsStream("resources/indicators/extractOutline.json");
             InputStream outputStream = Prompt.class.getResourceAsStream("resources/indicators/extractOutput.json")) {
            extractOutline = inputStreamToString(outlineStream);
            extractOutput = inputStreamToString(outputStream);
        } catch (IOException e) {
            throw new RuntimeException("加载指标提取模板失败", e);
        }
    }

    private static void loadReportPrompts(String reportType) {
        try {
            String pinyin = ReportType.getReportTypePinyin.get(reportType);
            try (InputStream structureStream =
                         Prompt.class.getResourceAsStream("resources/structures/" + pinyin + ".json");
                 InputStream templateStream =
                         Prompt.class.getResourceAsStream("resources/templates/" + pinyin + ".json")) {
                structureHashMap.put(reportType, inputStreamToString(structureStream));
                templateHashMap.put(reportType, inputStreamToString(templateStream));
            }
        } catch (IOException e) {
            throw new RuntimeException("加载报告模板失败: " + reportType, e);
        }
    }

    private static String inputStreamToString(InputStream is) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString();
    }

    public static void main(String[] args) {
        LOGGER.info(generateSystemPrompt);
        LOGGER.info(Utils.asterisks());
        LOGGER.info(generatePrompt);
        LOGGER.info(Utils.asterisks());
        LOGGER.info(indicatorSystemPrompt);
        LOGGER.info(Utils.asterisks());
        LOGGER.info(indicatorPrompt);
        LOGGER.info(Utils.asterisks());
        LOGGER.info(extractOutline);
        LOGGER.info(Utils.asterisks());
        LOGGER.info(extractOutput);
        for (String type : ReportType.reportTypeList) {
            LOGGER.info(Utils.asterisks());
            LOGGER.info(type + "模板");
            LOGGER.info(structureHashMap.get(type));
            LOGGER.info(Utils.asterisks());
            LOGGER.info(type + "提示词");
            LOGGER.info(templateHashMap.get(type));
        }
    }
}
