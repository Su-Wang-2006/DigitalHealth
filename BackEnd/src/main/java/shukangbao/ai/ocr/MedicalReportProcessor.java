package shukangbao.ai.ocr;

import java.util.List;
import java.util.Scanner;
import java.util.ArrayList;
import org.json.JSONObject;
import java.util.concurrent.TimeUnit;
import okhttp3.*;
import shukangbao.ai.Utils;

import java.util.logging.*;

public class MedicalReportProcessor {
    // ################### 配置参数 ###################
    private static JSONObject TEMPLATE;

    private static final OkHttpClient httpClient = Utils.HTTP_CLIENT;
    
    public static final Logger outPutLogger = Logger.getLogger(MedicalReportProcessor.class.getName());

    // ################### 主流程 ###################
    /**
     * 处理医疗报告主方法
     * 
     * @param fileUrls    需要处理的文件URL列表，支持格式：
     *                    - 图片：jpg/png（需包含图片扩展名）
     *                    - PDF：必须以.pdf结尾
     * @param reportType  报告类型标识，决定使用哪个模板：
     *                    - 示例值：处方，检验
     * @return 包含处理结果的JSON对象，结构：
     *         {
     *           ...
     *           ...       // 结构化数据（仅成功时存在）
     *           ...
     *         }
     */
    public static JSONObject processMedicalReports(List<String> fileUrls, String reportType) {
        if (!loadTemplate(reportType)) {
        	return new JSONObject()
                    .put("status", "ERROR")
                    .put("code", "5201")
                    .put("msg", ResponseWrapper.STATUS_CODE_MAP.get("5201"));
        }

        List<JSONObject> details = new ArrayList<>();    // 单个文件处理明细记录
        StringBuilder combinedContent = new StringBuilder(); // 合并所有文件内容
        
        for (String fileUrl : fileUrls) {
            JSONObject detail = new JSONObject().put("url", fileUrl);
            long ocrStart = System.currentTimeMillis();

            try {
                String content = null;
                String fileType = fileUrl.toLowerCase().endsWith(".pdf") ? "pdf" : "pic";
                System.out.println("OCR start processing");
                
             // 初始化百度OCR处理器
                BaiduOCRProcessor fileProcessor = new BaiduOCRProcessor(
                    ConfigManager.BAIDU_OCR_ACCESSTOKEN,
                    ConfigManager.BAIDU_OCR_QUERYTOKEN,
                    outPutLogger,
                    httpClient,
                    fileType
                );
                content = fileProcessor.processFile(fileUrl);
                
                System.out.println("OCR process complete");
                
                if (content != null) {
                    combinedContent.append(content).append("\n");
                    detail.put("status", "SUCCESS");
                    outPutLogger.info(ResponseWrapper.STATUS_CODE_MAP.get("0000") + fileUrl);
                } else {
                    handleContentError(content, fileUrl);
                    detail.put("status", "ERROR").put("error_code", "OCR_FAILED");
                }
            } catch (Exception e) {
                detail.put("status", "ERROR").put("error_code", "PROCESS_EXCEPTION");
                outPutLogger.info("⚠️ 处理异常：" + fileUrl);
            }finally {  
                long ocrDuration = System.currentTimeMillis() - ocrStart;
                detail.put("ocr_duration_ms", ocrDuration);
                outPutLogger.info("🕒 OCR处理耗时: " + ocrDuration + "ms - 文件: " + fileUrl);
            }
            details.add(detail);
        }

        if (combinedContent.length() == 0) {
        	outPutLogger.warning("5006: " + ResponseWrapper.STATUS_CODE_MAP.get("5006"));
        	return new JSONObject()
                    .put("status", "ERROR")
                    .put("code", "5006")
                    .put("msg", ResponseWrapper.STATUS_CODE_MAP.get("5006"))
                    .put("details", details);
        }
        
     // 调用Kimi进行分析处理  
        
        long kimiStart = System.currentTimeMillis();
        
        try {
            ReportProcessor processor = new ReportProcessor(
                ConfigManager.KIMI_MODEL,
                ConfigManager.KIMI_API_URL,
                ConfigManager.KIMI_API_KEY,
                httpClient,
                outPutLogger,
                TEMPLATE
            );
            String processResult = processor.process(
            		new JSONObject().put("markdown", combinedContent.toString()), 
            		String.join(", ", fileUrls));
            JSONObject structuredData = new JSONObject(processResult);
            
            long duration = System.currentTimeMillis() - kimiStart;
            outPutLogger.info("📊 ReportProcessor 处理耗时: " + duration + "ms");

            return structuredData;
        } catch (Exception e) {
            return new JSONObject()
                .put("status", "ERROR")
                .put("error", "DATA_PROCESSING_FAILED")
                .put("details", details);
        }
        
        
    }

    /**
     * 加载指定类型的JSON模板
     * 
     * @param reportType 模板类型标识，对应配置目录中的文件名
     *                   示例："处方" => /templates/处方模板.json
     * @return 加载成功返回true，失败false
     */
    private static boolean loadTemplate(String reportType) {
    	String templateContent = ConfigManager.TEMPLATES.get(reportType);
        if (templateContent == null) return false;
        
        try {
            TEMPLATE = new JSONObject(templateContent);
            return true;
        } catch (Exception e) { // 捕获流操作等其他异常
            outPutLogger.severe("ERROR 5201: " + ResponseWrapper.STATUS_CODE_MAP.get("5201") 
                    + "，详细原因: " + e.getMessage());
            return false;
        }
    }

    // 处理OCR错误详情
    private static void handleContentError(String content, String fileUrl) {
        try {
            JSONObject contentJson = new JSONObject(content);
            if (contentJson.has("error_msg") || contentJson.has("task_error")) {
                outPutLogger.info("错误详情: " + contentJson.getString("error_msg"));
            } else {
                outPutLogger.warning(ResponseWrapper.STATUS_CODE_MAP.get("5303") + "完整响应: " + contentJson.toString());
            }
        } catch (Exception e) {
            outPutLogger.warning("完整响应内容: " + content); 
        }
        outPutLogger.info("❌ 处理失败：" + fileUrl);
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        outPutLogger.info("请选择报告类型（例如：处方/检验/...）：");
        String reportType = scanner.nextLine().trim();

        if (!loadTemplate(reportType)) {
        	outPutLogger.severe("ERROR 5201: " + ResponseWrapper.STATUS_CODE_MAP.get("5201"));
        	scanner.close();
            return;
        }

        outPutLogger.info("请输入图片URL（每行一个，输入空行结束）：");
        List<String> imageUrls = new ArrayList<>();
        while (true) {
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) break;
            if (line.startsWith("http://") || line.startsWith("https://")) {
                imageUrls.add(line);
            } else {
                outPutLogger.info("CODE 5001: " + ResponseWrapper.STATUS_CODE_MAP.get("5001")+ line);
            }
        }
        
        scanner.close();

        if (imageUrls.isEmpty()) {
            outPutLogger.info("没有需要处理的URL");
            return;
        }

        JSONObject finalResult = processMedicalReports(imageUrls, reportType);
        outPutLogger.info("\n最终处理结果：\n" + finalResult.toString(2));
    }
}
