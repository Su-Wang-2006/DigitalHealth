package shukangbao.ai.storage;

import org.hibernate.Hibernate;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import shukangbao.ai.airep.DeepSeekClient;
import shukangbao.ai.database.Member;
import shukangbao.ai.database.MemberRepository;
import shukangbao.ai.database.OrganProfileService;
import shukangbao.ai.database.Report;
import shukangbao.ai.database.ReportImage;
import shukangbao.ai.database.ReportImageRepository;
import shukangbao.ai.database.ReportRepository;
import shukangbao.ai.database.ReportService;
import shukangbao.ai.metric.MetricService;
import shukangbao.ai.ocr.ConfigManager;
import shukangbao.ai.ocr.LocalImageOCRProcessor;
import shukangbao.ai.ocr.ReportProcessor;
import shukangbao.ai.storage.FileStorageService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * 处理报告上传的完整流程：
 * 1. 创建报告记录
 * 2. 保存文件到存储
 * 3. 创建图片记录
 * 4. 触发 OCR 处理
 */
@Service
public class UploadService {

    private static final Logger logger = Logger.getLogger(UploadService.class.getName());

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private ReportImageRepository reportImageRepository;

    @Autowired
    private ReportService reportService;

    @Autowired
    private OrganProfileService organProfileService;

    @Autowired
    private MetricService metricService;

    @Value("${storage.base-path:data/storage}")
    private String storagePath;

    /**
     * 上传报告
     */
    @Transactional
    public Report uploadReport(Long memberId, String reportType, String reportDate, List<MultipartFile> files)
            throws IOException {

        // 1. 获取成员信息
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found: " + memberId));

        // 2. 创建报告记录
        Report report = new Report();
        report.setMember(member);
        report.setReportType(reportType);
        report.setReportDate(reportDate);
        report.setStatus("pending");
        report = reportRepository.save(report);

        // 3. 保存文件并创建图片记录
        Long accountId = member.getAccount().getId();
        LocalDate date = reportDate != null ? LocalDate.parse(reportDate) : LocalDate.now();

        List<ReportImage> images = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);

            String relativePath = fileStorageService.store(file, accountId, memberId, date);

            ReportImage image = new ReportImage();
            image.setReport(report);
            image.setFilePath(relativePath);
            image.setPageIndex(i);
            images.add(reportImageRepository.save(image));
        }

        report.setImages(images);

        // 4. 异步触发 OCR 处理
        processReportAsync(report.getId(), reportType);

        return report;
    }

    /**
     * 异步处理报告 OCR 和结构化
     */
    @Async
    public void processReportAsync(Long reportId, String reportType) {
        try {
            Report report = reportRepository.findById(reportId).orElse(null);
            if (report == null) {
                return;
            }

            List<ReportImage> images = reportImageRepository.findByReportIdOrderByPageIndex(reportId);
            if (images.isEmpty()) {
                return;
            }

            // 初始化 OCR 处理器
            LocalImageOCRProcessor ocrProcessor = new LocalImageOCRProcessor();

            // 合并所有图片的 OCR 结果
            StringBuilder combinedOcr = new StringBuilder();
            for (ReportImage image : images) {
                String absolutePath = Paths.get(storagePath, image.getFilePath()).toString();
                String ocrResult = ocrProcessor.processLocalFile(absolutePath);
                if (ocrResult != null) {
                    combinedOcr.append(ocrResult).append("\n");
                }
            }

            if (combinedOcr.length() == 0) {
                reportService.updateStatus(reportId, "ocr_failed");
                return;
            }

            // 加载模板并初始化 Kimi 处理器
            String templatePath = "src/main/java/shukangbao/ai/ocr/resources/templates/" + reportType + ".json";
            if (!Files.exists(Paths.get(templatePath))) {
                templatePath = "src/main/java/shukangbao/ai/ocr/resources/templates/检验报告.json";
            }
            String templateContent = new String(Files.readAllBytes(Paths.get(templatePath)), "UTF-8");
            JSONObject templateJson = new JSONObject(templateContent);

            ReportProcessor kimiProcessor = new ReportProcessor(
                    ConfigManager.KIMI_MODEL,
                    ConfigManager.KIMI_API_URL,
                    ConfigManager.KIMI_API_KEY,
                    shukangbao.ai.Utils.HTTP_CLIENT,
                    logger,
                    templateJson);

            // 结构化处理
            JSONObject ocrInput = new JSONObject();
            ocrInput.put("markdown", combinedOcr.toString());
            String structuredJson = kimiProcessor.process(ocrInput, "report_" + reportId);

            // metric: 从 OCR 结构化 JSON 中提取指标并存储
            try {
                metricService.extractAndStoreFromStructuredJson(report, structuredJson);
            } catch (Exception metricEx) {
                logger.warning("metric extraction failed: " + metricEx.getMessage());
            }

            // 保存 OCR 和结构化结果
            reportService.saveOcrResult(reportId, combinedOcr.toString(), structuredJson);
            logger.info("structuring completed");

            // airep: 单份报告 AI 解读
            try {
                logger.info("airep analysis");
                DeepSeekClient deepSeekClient = new DeepSeekClient();
                JSONObject structuredJsonObj = new JSONObject(structuredJson);
                JSONObject interpretResult = deepSeekClient.reportInterpret(structuredJsonObj, reportType);

                if (interpretResult != null && "0000".equals(interpretResult.optString("code"))) {
                    String aiInterpretation = interpretResult.optString("data", "");
                    reportService.saveReportSummary(reportId, aiInterpretation);
                    logger.info("airep interpretation completed");
                } else {
                    String errorMsg = interpretResult != null ? interpretResult.optString("msg") : "null response";
                    logger.warning("airep interpretation failed: " + errorMsg);
                }
            } catch (Exception airepEx) {
                logger.warning("airep interpretation failed: " + airepEx.getMessage());
            }

            // aiprof: 器官画像更新，跨报告聚合
            try {
                logger.info("aiprof analysis");
                organProfileService.updateOrganProfiles(reportId, structuredJson, reportType);
                logger.info("organ profile update completed");
            } catch (Exception aiEx) {
                logger.warning("organ profile update failed: " + aiEx.getMessage());
            }

            logger.info("processed successfully");

        } catch (Exception e) {
            logger.severe("OCR processing failed: " + e.getMessage());
            reportService.updateStatus(reportId, "processing_failed");
        }
    }

    /**
     * 获取成员的所有报告
     */
    public List<Report> getReportsByMember(Long memberId) {
        return reportRepository.findByMemberId(memberId);
    }

    /**
     * 获取报告的所有图片
     */
    public List<ReportImage> getReportImages(Long reportId) {
        return reportImageRepository.findByReportIdOrderByPageIndex(reportId);
    }

    /**
     * 获取成员的报告，并初始化图片集合
     */
    @Transactional(readOnly = true)
    public List<Report> getReportsByMemberWithImages(Long memberId) {
        List<Report> reports = reportRepository.findByMemberId(memberId);
        for (Report report : reports) {
            Hibernate.initialize(report.getImages());
        }
        return reports;
    }
}
