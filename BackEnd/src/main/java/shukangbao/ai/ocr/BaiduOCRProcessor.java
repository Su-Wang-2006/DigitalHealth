package shukangbao.ai.ocr;

import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONObject;
import shukangbao.ai.Utils;

import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public class BaiduOCRProcessor {
    private final String accessToken;
    private final String queryToken;
    private final Logger outPutLogger;
    private final OkHttpClient httpClient;
    private final String fileType;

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

    public String processFile(String url) {
        String taskId = createTask(url);
        return taskId != null ? queryTaskResult(taskId) : null;
    }

    private String createTask(String url) {
        try {
            String fileName = url.substring(url.lastIndexOf('/') + 1).replaceAll("[?#].*", "");

            RequestBody body = new FormBody.Builder()
                    .add("file_url", url)
                    .add("file_name", fileName)
                    .build();

            try (Response ocrResponse = httpClient.newCall(
                    new Request.Builder()
                            .url(createUrl())
                            .post(body)
                            .build()
            ).execute()) {
                JSONObject json = new JSONObject(ocrResponse.body().string());
                if (json.getInt("error_code") == 0) {
                    return json.getJSONObject("result").getString("task_id");
                }
                String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5005");
                String errorMsg = statusMessage + " - " + json.optString("error_msg");
                outPutLogger.warning("创建 OCR 任务失败: " + json);
                return new ResponseWrapper("5005", errorMsg).toString();
            }
        } catch (Exception e) {
            String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5001");
            String errMsg = statusMessage + url + "-" + e.getClass().getSimpleName();
            outPutLogger.warning(statusMessage);
            return new ResponseWrapper("5001", errMsg).toString();
        }
    }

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
                    outPutLogger.fine("Baidu Query Response: " + responseStr);
                    JSONObject fullResponse = new JSONObject(responseStr);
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

                    return switch (fileType) {
                        case "pdf" -> handlePdfResult(result);
                        case "pic" -> handleImageResult(result);
                        default -> {
                            String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5004");
                            String errMsg = statusMessage + fileType;
                            outPutLogger.warning(statusMessage);
                            yield new ResponseWrapper("5004", errMsg).toString();
                        }
                    };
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

    private String handlePdfResult(JSONObject result) {
        return switch (result.getString("status")) {
            case "success" -> parseMarkdown(result.getString("markdown_url"));
            case "failed" -> {
                String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5003");
                String errMsg = statusMessage + "-" + result.optString("task_error");
                outPutLogger.warning(errMsg);
                yield new ResponseWrapper("5003", errMsg).toString();
            }
            default -> null;
        };
    }

    private String handleImageResult(JSONObject result) {
        return switch (result.getString("status")) {
            case "success" -> parseMarkdown(result.getString("markdown_url"));
            case "failed" -> {
                String statusMessage = ResponseWrapper.STATUS_CODE_MAP.get("5003");
                String errMsg = statusMessage + "-" + result.optString("task_error");
                outPutLogger.warning(errMsg);
                yield new ResponseWrapper("5003", errMsg).toString();
            }
            default -> null;
        };
    }

    private String parseMarkdown(String markdownUrl) {
        try {
            Request request = new Request.Builder().url(markdownUrl).build();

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
        Logger logger = Logger.getLogger(BaiduOCRProcessor.class.getName());
        OkHttpClient client = Utils.HTTP_CLIENT;

        BaiduOCRProcessor processor = new BaiduOCRProcessor(
                ConfigManager.BAIDU_OCR_ACCESSTOKEN,
                ConfigManager.BAIDU_OCR_QUERYTOKEN,
                logger,
                client,
                "pdf"
        );

        String testFileUrl = "https://duohaoshukang.oss-cn-shanghai.aliyuncs.com/prod/report/%E6%A3%80%E6%9F%A5%E6%8A%A5%E5%91%8A/jcbg1.jpg";
        String result = processor.processFile(testFileUrl);
        logger.info("OCR 处理结果:\n" + result);
    }
}
