package shukangbao.ai.airep;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Properties;

import shukangbao.ai.ReportType;
import shukangbao.ai.Utils;

public class Prompt {

	public static String generateSystemPrompt; // 系统提示词
	public static String generatePrompt; // 系统提示词
	public static String indicatorSystemPrompt; // 指标提示词
	public static String indicatorPrompt; // 指标提示词
	public static String extractOutline; // 指标提取模板
	public static String extractOutput; // 指标提取模板
	
	// AI解读模板：key=报告类型，value=报告模板 in Json
	public static HashMap<String, String> structureHashMap = new HashMap<>();
	
	// AI模板提示词：key=报告类型，value=报告模板提示词 in Json
	public static HashMap<String, String> templateHashMap = new HashMap<>();

	static {
		loadSystemPrompts();
		loadIndicatorPrompts();
		for (String reportType: ReportType.reportTypeList) {
			loadReportPrompts(reportType);
		}
	}

	/**
	 * 加载系统提示词
	 */
	private static void loadSystemPrompts() {
		try {
			Properties properties = new Properties();
			InputStream is = Prompt.class.getResourceAsStream("resources/prompts.properties");
			properties.load(is);
			generateSystemPrompt = properties.getProperty("generateSystemPrompt");
			generatePrompt = properties.getProperty("generatePrompt");
			indicatorSystemPrompt = properties.getProperty("indicatorSystemPrompt");
            indicatorPrompt = properties.getProperty("indicatorPrompt");
			is.close();
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}
	
	private static void loadIndicatorPrompts() {
		try {
			InputStream is1 = Prompt.class.getResourceAsStream("resources/indicators/extractOutline.json");
			extractOutline = inputStreamToString(is1);
			is1.close();
			InputStream is2 = Prompt.class.getResourceAsStream("resources/indicators/extractOutput.json");
			extractOutput = inputStreamToString(is2);
			is2.close();
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	/**
	 * 加载每种报告的提示词
	 */
	private static void loadReportPrompts(String reportType) {
		try {
			String pinyin = ReportType.getReportTypePinyin.get(reportType);
			
			InputStream isS = Prompt.class.getResourceAsStream("resources/structures/"+ pinyin + ".json");
			structureHashMap.put(reportType, inputStreamToString(isS));
			isS.close();
			
			InputStream isT = Prompt.class.getResourceAsStream("resources/templates/" + pinyin + ".json");
			templateHashMap.put(reportType, inputStreamToString(isT));
			isT.close();
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}
	
	private static String inputStreamToString(InputStream is) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n"); // Append newline if needed
            }
        }
        return sb.toString();
    }
	


	public static void main(String[] args) {
		System.out.println(Prompt.generateSystemPrompt);
		System.out.println(Utils.asterisks());
		System.out.println(Prompt.generatePrompt);
		System.out.println(Utils.asterisks());
		System.out.println(Prompt.indicatorSystemPrompt);
		System.out.println(Utils.asterisks());
		System.out.println(Prompt.indicatorPrompt);
		System.out.println(Utils.asterisks());
		System.out.println(Prompt.extractOutline);
		System.out.println(Utils.asterisks());
		System.out.println(Prompt.extractOutput);
		for (String type: ReportType.reportTypeList) {
			System.out.println(Utils.asterisks());
			System.out.println(type + "模板");
			System.out.println(structureHashMap.get(type));
			System.out.println(Utils.asterisks());
			System.out.println(type + "提示词");
			System.out.println(templateHashMap.get(type));
		}
	}
}
