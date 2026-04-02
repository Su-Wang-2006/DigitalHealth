package shukangbao.ai.ocr;

import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import org.json.JSONObject;

import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import shukangbao.ai.Utils;

/**
 * 本地图片OCR处理器 - 基于Base64上传
 *
 * 功能：读取本地图片文件，转换为Base64，直接发送给百度OCR API进行识别。
 * 优势：不需要将图片上传到公网可访问的URL（如阿里云OSS）。
 *
 * 支持格式：jpg, jpeg, png, bmp, pdf
 * 大小限制：≤4MB
 */
public class LocalImageOCRProcessor {

    private final String accessToken;
    private final String queryToken;
    private final Logger logger;
    private final OkHttpClient httpClient;

    /**
     * 构造函数
     *
     * @param accessToken 百度OCR API访问令牌
     * @param queryToken  结果查询专用令牌
     * @param logger      日志记录器
     * @param httpClient  HTTP客户端（复用连接池）
     */
    public LocalImageOCRProcessor(String accessToken, String queryToken,
                                  Logger logger, OkHttpClient httpClient) {
        this.accessToken = accessToken;
        this.queryToken = queryToken;
        this.logger = logger;
        this.httpClient = httpClient;
    }

    /**
     * 便捷构造 - 使用默认配置
     */
    public LocalImageOCRProcessor() {
        this(ConfigManager.BAIDU_OCR_ACCESSTOKEN,
                ConfigManager.BAIDU_OCR_QUERYTOKEN,
                Logger.getLogger(LocalImageOCRProcessor.class.getName()),
                Utils.HTTP_CLIENT);
    }

    /**
     * 处理本地图片文件
     *
     * @param localFilePath 本地图片文件路径
     * @return OCR识别结果（Markdown格式），失败返回null
     */
    public String processLocalFile(String localFilePath) {
        File file = new File(localFilePath);
        if (!file.exists()) {
            logger.warning("文件不存在: " + localFilePath);
            return null;
        }

        try {
            // 1. 读取文件并转Base64
            byte[] fileBytes = Files.readAllBytes(file.toPath());
            String base64Str = Base64.getEncoder().encodeToString(fileBytes);

            // 2. 获取文件类型
            String fileType = getFileType(localFilePath);

            // 3. 创建任务
            String taskId = createTaskWithBase64(base64Str, file.getName(), fileType);
            if (taskId == null || taskId.startsWith("{")) {
                // 返回的是错误JSON
                return null;
            }

            // 4. 查询结果
            return queryTaskResult(taskId, fileType);

        } catch (IOException e) {
            logger.severe("读取文件失败: " + e.getMessage());
            return null;
        }
    }

    /**
     * 批量处理本地图片
     *
     * @param localFilePaths 文件路径列表
     * @return 合并后的OCR文本
     */
    public String processMultipleFiles(String... localFilePaths) {
        StringBuilder combined = new StringBuilder();
        for (String path : localFilePaths) {
            String result = processLocalFile(path);
            if (result != null) {
                combined.append(result).append("\n");
            }
        }
        return combined.length() > 0 ? combined.toString() : null;
    }

    /**
     * 创建OCR任务（Base64方式）
     */
    private String createTaskWithBase64(String base64Data, String fileName, String fileType) {
        try {
            // 百度API接受原始Base64，不需要URL编码
            RequestBody body = new FormBody.Builder()
                    .add("file_data", base64Data)
                    .add("file_name", fileName)
                    .build();

            String url = "https://aip.baidubce.com/rest/2.0/brain/online/v2/parser/task?access_token=" + accessToken;

            Request request = new Request.Builder()
                    .url(url)
                    .post(body)
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                String responseStr = response.body().string();
                JSONObject json = new JSONObject(responseStr);

                if (json.optInt("error_code", -1) == 0) {
                    String taskId = json.getJSONObject("result").getString("task_id");
                    logger.info("任务创建成功: " + taskId);
                    return taskId;
                } else {
                    String errorMsg = json.optString("error_msg", "未知错误");
                    logger.warning("创建任务失败: " + errorMsg + " | 响应: " + responseStr);
                    return null;
                }
            }
        } catch (Exception e) {
            logger.severe("创建OCR任务异常: " + e.getMessage());
            return null;
        }
    }

    /**
     * 轮询查询任务结果
     */
    private String queryTaskResult(String taskId, String fileType) {
        String url = "https://aip.baidubce.com/rest/2.0/brain/online/v2/parser/task/query?access_token=" + queryToken;
        int maxRetries = 15;
        int retryCount = 0;

        while (retryCount++ < maxRetries) {
            try {
                TimeUnit.SECONDS.sleep(2);

                RequestBody body = new FormBody.Builder()
                        .add("task_id", taskId)
                        .build();

                Request request = new Request.Builder()
                        .url(url)
                        .post(body)
                        .build();

                try (Response response = httpClient.newCall(request).execute()) {
                    String responseStr = response.body().string();
                    JSONObject json = new JSONObject(responseStr);

                    if (json.isNull("result")) {
                        logger.warning("查询结果为空，重试中... (" + retryCount + "/" + maxRetries + ")");
                        continue;
                    }

                    JSONObject result = json.getJSONObject("result");
                    String status = result.optString("status", "");

                    switch (status) {
                        case "running":
                        case "pending":
                            logger.info("任务处理中... (" + retryCount + "/" + maxRetries + ")");
                            continue;
                        case "success":
                            String markdownUrl = result.optString("markdown_url", "");
                            if (!markdownUrl.isEmpty()) {
                                return downloadMarkdown(markdownUrl);
                            }
                            logger.warning("成功但无markdown_url");
                            return null;
                        case "failed":
                            String taskError = result.optString("task_error", "未知错误");
                            logger.warning("任务失败: " + taskError);
                            return null;
                        default:
                            logger.warning("未知状态: " + status);
                            return null;
                    }
                }
            } catch (Exception e) {
                logger.warning("查询异常: " + e.getMessage());
            }
        }

        logger.warning("查询超时，已达最大重试次数");
        return null;
    }

    /**
     * 下载Markdown结果
     */
    private String downloadMarkdown(String markdownUrl) {
        try {
            Request request = new Request.Builder()
                    .url(markdownUrl)
                    .get()
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    return response.body().string();
                }
            }
        } catch (Exception e) {
            logger.warning("下载Markdown失败: " + e.getMessage());
        }
        return null;
    }

    /**
     * 获取文件类型
     */
    private String getFileType(String filePath) {
        String lower = filePath.toLowerCase();
        if (lower.endsWith(".pdf"))
            return "pdf";
        return "pic";
    }

}