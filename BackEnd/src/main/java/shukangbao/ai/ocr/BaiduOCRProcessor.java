package shukangbao.ai.ocr;

import java.util.concurrent.TimeUnit;
import okhttp3.*;
import shukangbao.ai.Utils;

import java.util.logging.Logger;
import org.json.JSONObject;

public class BaiduOCRProcessor {
    private final String accessToken;
    private final String queryToken;
    private final Logger outPutLogger;
    private final OkHttpClient httpClient;
    private final String fileType;

    /**
     * 构造函数
     * 
     * @param baiduOcrAccessToken 百度OCR API访问令牌
     * @param baiduOcrQueryToken  结果查询专用令牌
     * @param outPutLogger        日志记录器实例
     * @param httpClient          配置好的HTTP客户端（复用连接池）
     * @param fileType            文件类型标识（不区分大小写，"PDF"会被转为小写）
     */
    public BaiduOCRProcessor(String baiduOcrAccessToken, String baiduOcrQueryToken, Logger outPutLogger,
            OkHttpClient httpClient, String fileType) {
        this.accessToken = baiduOcrAccessToken;
        this.queryToken = baiduOcrQueryToken;
        this.outPutLogger = outPutLogger;
        this.httpClient = httpClient;
        this.fileType = fileType.toLowerCase();
    }

    private String createUrl() {
        return "https://aip.baidubce.com/rest/2.0/brain/online/v2/parser/task?access_token=" + accessToken;
    }

    private String queryUrl() {
        return "https://aip.baidubce.com/rest/2.0/brain/online/v2/parser/task/query?access_token=" + queryToken;
    }

    /**
     * 处理文件主流程
     * 
     * @param url 需要处理的文件URL地址（需公网可访问）
     * @return 成功返回识别内容字符串，失败返回包含错误信息的JSON字符串
     */
    public String processFile(String url) {
        String taskId = createTask(url);
        return taskId != null ? queryTaskResult(taskId) : null;
    }

    /**
     * 创建OCR处理任务
     * 
     * @param url 需要处理的文件公网URL
     * @return 成功返回任务ID（格式："task_123456"），失败返回null
     */
    private String createTask(String url) {
        try {
            String fileName = url.substring(url.lastIndexOf('/') + 1)
                    .replaceAll("[?#].*", "");

            RequestBody body = new FormBody.Builder()
                    .add("file_url", url)
                    .add("file_name", fileName)
                    .build();

            try (Response ocrResponse = httpClient.newCall(
                    new Request.Builder()
                            .url(createUrl())
                            .post(body)
                            .build())
                    .execute()) {
                JSONObject json = new JSONObject(ocrResponse.body().string());
                if (json.getInt("error_code") == 0) {
                    return json.getJSONObject("result").getString("task_id");
                }
                String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5005");
                String errorMsg = statusMessage + " - " + json.optString("error_msg");
                System.out.println(json);
                outPutLogger.warning(errorMsg);
                return new ResponseWrapper("5005", errorMsg).toString();
            }
        } catch (Exception e) {
            String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5001");
            String errMsg = statusMessage + url + "-" + e.getClass().getSimpleName();
            outPutLogger.warning(statusMessage);
            return new ResponseWrapper("5001", errMsg).toString();

        }
    }

    /**
     * 轮询查询任务结果
     * 
     * @param taskId 任务ID（从createTask返回）
     * @return 识别结果内容（成功）或错误信息（失败）
     * 
     *         重试策略：
     *         - 最多重试10次
     *         - 每次间隔1秒（总最大等待时间约10秒）
     */
    private String queryTaskResult(String taskId) {
        int retryCount = 0;
        while (retryCount++ < 10) {
            try {
                TimeUnit.SECONDS.sleep(1);
                RequestBody body = new FormBody.Builder()
                        .add("task_id", taskId)
                        .build();

                Request request = new Request.Builder()
                        .url(queryUrl())
                        .post(body)
                        .build();

                try (Response response = httpClient.newCall(request).execute()) {
                    String responseStr = response.body().string();
                    System.out.println("DEBUG: Baidu Query Response: " + responseStr);
                    JSONObject fullResponse = new JSONObject(responseStr);
                    // Check if "result" exists and is not null before accessing
                    if (fullResponse.isNull("result")) {
                        String statusMessage = "OCR Query Failed: 'result' field is missing or null. Full response: "
                                + responseStr;
                        outPutLogger.warning(statusMessage);
                        return new ResponseWrapper("5006", statusMessage).toString();
                    }
                    JSONObject result = fullResponse.getJSONObject("result");
                    String status = result.getString("status");

                    if ("running".equals(status) || "pending".equals(status)) {
                        continue;
                    }

                    switch (fileType) {
                        case "pdf":
                            return handlePdfResult(result);
                        case "pic":
                            return handleImageResult(result);
                        default:
                            String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5004");
                            String errMsg = statusMessage + fileType;
                            outPutLogger.warning(statusMessage);
                            return new ResponseWrapper("5004", errMsg).toString();
                    }
                }
            } catch (Exception e) {
                String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5006");
                String errMsg = statusMessage + e.getMessage();
                outPutLogger.warning(errMsg);
                return new ResponseWrapper("5006", errMsg).toString();
            }
        }
        return null;
    }

    /**
     * 处理PDF识别结果
     * 
     * @param result 百度API返回的result对象
     * @return 识别的文本内容 或 错误信息（封装为ResponseWrapper）
     */
    private String handlePdfResult(JSONObject result) {
        switch (result.getString("status")) {
            case "success":
                return parseMarkdown(result.getString("markdown_url"));
            case "failed":
                String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5003");
                String errMsg = statusMessage + "-" + result.optString("task_error");
                outPutLogger.warning(errMsg);
                return new ResponseWrapper("5003", errMsg).toString();
            default:
                return null;
        }
    }

    /**
     * 处理图片识别结果
     * 
     * @param result 百度API返回的result对象
     * @return 识别内容的Markdown文本 或 错误信息
     */
    private String handleImageResult(JSONObject result) {
        switch (result.getString("status")) {
            case "success":
                return parseMarkdown(result.getString("markdown_url"));
            case "failed":
                String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5003");
                String errMsg = statusMessage + "-" + result.optString("task_error");
                outPutLogger.warning(errMsg);
                return new ResponseWrapper("5003", errMsg).toString();
            default:
                return null;
        }
    }

    /**
     * 下载Markdown格式的识别结果
     * 
     * @param markdownUrl 百度返回的临时下载地址
     * @return Markdown内容 或 错误信息
     */
    private String parseMarkdown(String markdownUrl) {
        try {
            Request request = new Request.Builder()
                    .url(markdownUrl)
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5102");
                    String errMsg = statusMessage + ": HTTP" + response.code();
                    outPutLogger.warning(errMsg);
                    return new ResponseWrapper("5002", errMsg).toString();
                }
                return response.body().string();
            }
        } catch (Exception e) {
            String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5101");
            String errMsg = statusMessage + ": HTTP" + e.getMessage();
            outPutLogger.warning(errMsg);
            return new ResponseWrapper("5101", errMsg).toString();
        }
    }

    public static void main(String[] args) {
        // 使用默认的Logger和OkHttpClient
        Logger logger = Logger.getLogger(BaiduOCRProcessor.class.getName());
        OkHttpClient client = Utils.HTTP_CLIENT;

        // 请替换为实际的access_token和query_token
        BaiduOCRProcessor processor = new BaiduOCRProcessor(
                "https://aip.baidubce.com/rest/2.0/brain/online/v2/parser/task?access_token="
                        + ConfigManager.BAIDU_OCR_ACCESSTOKEN,
                "https://aip.baidubce.com/rest/2.0/brain/online/v2/parser/task/query?access_token="
                        + ConfigManager.BAIDU_OCR_QUERYTOKEN,
                logger,
                client,
                "pdf" // 测试PDF文件处理
        );

        String testFileUrl = "https://duohaoshukang.oss-cn-shanghai.aliyuncs.com/prod/report/%E6%A3%80%E6%9F%A5%E6%8A%A5%E5%91%8A/jcbg1.jpg\r\n";

        // 执行处理流程
        String result = processor.processFile(testFileUrl);
        System.out.println("OCR处理结果：\n" + result);
    }
}
