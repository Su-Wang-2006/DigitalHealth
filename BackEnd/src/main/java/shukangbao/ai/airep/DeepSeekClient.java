package shukangbao.ai.airep;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import okhttp3.*;
import shukangbao.ai.Utils;

import java.io.IOException;
import java.io.InputStream;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DeepSeekClient implements LLMClient {
	private static String URL; // 大模型的api地址
	private static String KEY; // 大模型的token
	private static final int MAX_RETRIES = 3; // 每次请求3次
	private static final long RETRY_DELAY_MS = 10000;
	// 做一次完整任务（报告解读或指标提取）所存储的信息
	// 每次开始新任务即清空历史信息
	private List<Message> historyMessages = new ArrayList<Message>();
	private static final Logger LOGGER = Logger.getLogger(DeepSeekClient.class.getName());
	private static String INIT_ERROR = null;

	static {
		Properties properties = new Properties();
		try {
			InputStream is = DeepSeekClient.class.getResourceAsStream("resources/config.properties");
			if (is == null) {
				INIT_ERROR = "找不到 config.properties 文件";
			} else {
				properties.load(is);
				URL = properties.getProperty("DeepSeekUrl");
				KEY = properties.getProperty("DeepSeekKey");

				if (URL == null || URL.trim().isEmpty()) {
					INIT_ERROR = "配置文件中缺少 DeepSeekUrl";
				} else if (KEY == null || KEY.trim().isEmpty()) {
					INIT_ERROR = "配置文件中缺少 DeepSeekKey";
				} else {
					// 验证URL格式
					try {
						new java.net.URL(URL);
					} catch (java.net.MalformedURLException e) {
						INIT_ERROR = "DeepSeekUrl 格式错误: " + e.getMessage();
					}
				}
			}
		} catch (IOException e) {
			INIT_ERROR = "配置文件读取失败: " + e.getMessage();
		} catch (Exception e) {
			INIT_ERROR = "配置加载异常: " + e.getMessage();
		}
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
			Message msg = this.historyMessages.get(i);
			if (msg.getRole().equals(role)) {
				msg.setContent(msg.getContent() + content);
				return true;
			}
		}
		return false;
	}

	// 使用内部historyMessages构造请求
	public String sendRequest() {
		if (INIT_ERROR != null) {
			return buildResponse("5003", INIT_ERROR);
		}

		if (historyMessages == null || historyMessages.isEmpty()) {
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
				String errorResponse = handleException(e, retryCount);
				// 不可重试或已达最大重试次数，直接返回
				if (!shouldRetry(e, retryCount)) {
					return errorResponse;
				}
			}
			retryCount++;
		}

		// 理论上不会到达这里，但作为保险返回通用错误
		return buildResponse("5000", "所有重试均失败");
	}

	// 修改为无参方法
	private String executeSingleRequest() throws Exception {
		RequestBody requestBody = RequestBodyFactory.DeepSeekRequestBodyJson(this.historyMessages);
		JSONObject requestBodyJson = requestBody.toJSONObject();
		String jsonString = requestBodyJson.toString();
		MediaType JSON = MediaType.parse("application/json; charset=utf-8");
		okhttp3.RequestBody okHttpBody = okhttp3.RequestBody.create(jsonString, JSON);

		Request request = new Request.Builder().url(URL).post(okHttpBody).addHeader("Content-Type", "application/json")
				.addHeader("Accept", "application/json").addHeader("Authorization", "Bearer " + KEY).build();

		try (Response response = Utils.HTTP_CLIENT.newCall(request).execute()) {
			int statusCode = response.code();
			ResponseBody body = response.body();
			if (body == null) {
				throw new HttpStatusException(5002);
			}
			String responseBody = body.string();

			if (statusCode == 200) {
				JSONObject responseJson = new JSONObject(responseBody);
				if (responseJson.has("choices") && !responseJson.isNull("choices")) {
					JSONArray choices = responseJson.getJSONArray("choices");
					if (!choices.isEmpty()) {
						JSONObject choice = choices.getJSONObject(0);
						if (choice.has("message") && !choice.isNull("message")) {
							JSONObject messageObj = choice.getJSONObject("message");
							String responseContent = messageObj.getString("content");

							Message assistantMessage = new Message("assistant", responseContent);
							this.historyMessages.add(assistantMessage);
							// 返回成功的ResponseWrapper
							return buildResponse("0000", responseContent);
						}
					}
				}
				// API响应格式错误，抛出异常
				throw new HttpStatusException(5002);
			} else {
				// 可重试的HTTP错误、不可重试的HTTP错误，抛出异常
				throw new HttpStatusException(statusCode);
			}
		}
	}

	private String handleException(Exception e, int retryCount) {
		// 1. 分类：将异常映射为错误码
		String errorCode = classifyException(e);

		// 2. 统一处理：生成JSON响应
		return buildResponse(errorCode, e.getMessage());
	}

	// 异常分类：将异常映射为错误码
	private String classifyException(Exception e) {
		if (e instanceof InterruptedException) {
			Thread.currentThread().interrupt();
			return "9999";
		} else if (e instanceof HttpStatusException) {
			HttpStatusException hse = (HttpStatusException) e;
			return String.valueOf(hse.getStatusCode());
		} else if (e instanceof SocketTimeoutException) {
			return "5004"; // 请求超时错误码
		} else if (e instanceof IOException) {
			return "5001";
		} else if (e instanceof JSONException) {
			return "4001";
		} else {
			return "5000";
		}
	}

	private String buildResponse(String statusCode, String detail) {
		String baseMsg = ResponseWrapper.STATUS_CODE_MAP.get(statusCode);
		if (baseMsg == null) {
			baseMsg = "请求失败，状态码: " + statusCode;
		}
		String response;
		// 成功响应：datail字段为内容
		if ("0000".equals(statusCode)) {
			response = new ResponseWrapper("0000", baseMsg, detail).toString();
		} else {
			// 错误响应：拼接详细信息
			String fullMsg = (detail != null && !detail.isEmpty()) ? baseMsg + ": " + detail : baseMsg;
			response = new ResponseWrapper(statusCode, fullMsg).toString();
		}
		// 统一记录日志
		logResponse(statusCode, response);
		return response;
	}

	// 重归类：根据错误码判断是否可重试
	private boolean isRetryableError(String errorCode, int retryCount) {
		if (retryCount >= MAX_RETRIES) {
			return false;
		}
		// 可重试的错误码
		return errorCode.equals("429") || errorCode.equals("500") || errorCode.equals("503") || errorCode.equals("5001")
				|| errorCode.equals("5002") || errorCode.equals("5004") || errorCode.equals("5000");
	}

	// 统一处理：根据错误码生成JSON响应

	// 记录日志（使用java.util.logging）
	private void logResponse(String statusCode, String jsonResponse) {
		try {
			// 直接记录原始JSON响应（已包含code, msg, data）
			if ("0000".equals(statusCode)) {
				// 成功响应使用INFO级别
				LOGGER.info(jsonResponse);
			} else {
				// 根据错误码选择日志级别
				if (isRetryableError(statusCode, -1)) {
					// 可重试错误使用WARNING
					LOGGER.warning(jsonResponse);
				} else {
					// 不可重试错误使用SEVERE
					LOGGER.severe(jsonResponse);
				}
			}
		} catch (Exception e) {
			// 日志记录失败不影响主流程
			LOGGER.log(Level.SEVERE, "日志记录失败: " + e.getMessage(), e);
		}
	}
	// 处理异常：分类 -> 重归类 -> 统一处理

	// 判断是否需要重试
	private boolean shouldRetry(Exception e, int retryCount) {
		// 1. 分类：将异常映射为错误码
		String statusCode = classifyException(e);

		// 2. 重归类：判断是否可重试
		return isRetryableError(statusCode, retryCount);
	}

	// 自定义异常类，用于传递HTTP状态码
	private static class HttpStatusException extends Exception {
		private final int statusCode;

		public HttpStatusException(int statusCode) {
			super("HTTP错误: " + statusCode);
			this.statusCode = statusCode;
		}

		public int getStatusCode() {
			return statusCode;
		}
	}

	@Override
	public JSONObject reportInterpret(JSONObject jsonReport, String reportType) {
		try {
			if (jsonReport == null) {
				return new JSONObject(buildResponse("4001", "输入报告为null"));
			}
			if (reportType == null || reportType.trim().isEmpty()) {
				return new JSONObject(buildResponse("4001", "报告类型为空"));
			}

			String jsonContent = jsonReport.toString();
			this.historyMessages.clear();

			String generateSystemPrompt = Prompt.generateSystemPrompt;
			if (generateSystemPrompt == null)
				return new JSONObject(buildResponse("4001", "未找到解读系统提示词:"));
			Message systemMessage = new Message("system", generateSystemPrompt);
			this.historyMessages.add(systemMessage);

			String template = Prompt.templateHashMap.get(reportType);
			if (template == null) {
				return new JSONObject(buildResponse("4001", "未找到报告类型: " + reportType));
			}

			String structure = Prompt.structureHashMap.get(reportType);
			if (structure == null) {
				return new JSONObject(buildResponse("4001", "未找到报告结构: " + reportType));
			}

			String prompt = Prompt.generatePrompt;
			if (prompt == null) {
				return new JSONObject(buildResponse("4001", "解读提示词为空"));
			}

			Message userMessage = new Message("user", "医疗报告信息:" + jsonContent + "\n" + "Json式解读范式与要求:" + template + "\n"
					+ "解读内容要求：" + prompt + "\n" + "输出json结构（严格遵守）：" + structure);
			this.historyMessages.add(userMessage);

			return new JSONObject(sendRequest());
		} catch (org.json.JSONException e) {
			return new JSONObject(buildResponse("4001", "JSON解析失败: " + e.getMessage()));
		} catch (Exception e) {
			return new JSONObject(buildResponse("5000", "reportInterpret执行失败: " + e.getMessage()));
		}
	}

	@Override
	public JSONObject indicatorExtract(JSONObject jsonReport) {
		try {
			if (jsonReport == null) {
				return new JSONObject(buildResponse("4001", "输入报告为null"));
			}
			String jsonContent = jsonReport.toString();
			this.historyMessages.clear();
			String indicatorSystemPrompt = Prompt.indicatorSystemPrompt;
			if (indicatorSystemPrompt == null)
				return new JSONObject(buildResponse("4001", "未找到指标提取系统提示词:"));
			Message systemMessage = new Message("system", indicatorSystemPrompt);
			this.historyMessages.add(systemMessage);

			String extractOutline = Prompt.extractOutline;
			String extractOutput = Prompt.extractOutput;

			if (extractOutline == null || extractOutput == null) {
				return new JSONObject(buildResponse("4001", "提取大纲或输出格式为空"));
			}

			Message userMessage = new Message("user", "医疗报告信息：" + jsonContent + "\n" + "提取指标大纲：" + extractOutline + "\n"
					+ "提取规则:" + Prompt.indicatorPrompt + "\n" + "输出json结构（严格遵守）:" + extractOutput);
			this.historyMessages.add(userMessage);

			return new JSONObject(sendRequest());
		} catch (org.json.JSONException e) {
			return new JSONObject(buildResponse("4001", "响应解析失败: " + e.getMessage()));
		} catch (Exception e) {
			return new JSONObject(buildResponse("5000", "执行失败: " + e.getMessage()));
		}
	}

	public static void main(String[] args) {
		List<Message> messages = new ArrayList<Message>();
		messages.add(new Message("user", "请对比C++和Java,返回json"));

		LLMClient client = new DeepSeekClient();

		// 先添加消息到历史
		for (Message message : messages) {
			((DeepSeekClient) client).addMessageToHistory(message);
		}

		// 然后直接发送请求
		String res = ((DeepSeekClient) client).sendRequest();
		System.out.println(res);
	}
}