package shukangbao.ai.database;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import shukangbao.ai.airep.Prompt;
import shukangbao.ai.common.Desensitizer;
import shukangbao.ai.common.JsonTemplateOrderer;
import shukangbao.ai.ocr.ConfigManager;

/**
 * 报告服务，负责保存结构化结果和维护处理状态。
 *
 * 注意：写入数据库的文本数据会先做脱敏处理。
 */
@Service
public class ReportService {

    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_OCR_PROCESSING = "ocr_processing";
    public static final String STATUS_STRUCTURING = "structuring";
    public static final String STATUS_POST_PROCESSING = "post_processing";
    public static final String STATUS_AI_SUMMARY_GENERATING = "ai_summary_generating";
    public static final String STATUS_PORTRAIT_GENERATING = "portrait_generating";
    public static final String STATUS_COMPLETED = "completed";
    public static final String STATUS_OCR_FAILED = "ocr_failed";
    public static final String STATUS_STRUCTURING_FAILED = "structuring_failed";
    public static final String STATUS_PORTRAIT_FAILED = "portrait_failed";
    public static final String STATUS_PROCESSING_FAILED = "processing_failed";

    @Autowired
    private ReportRepository reportRepository;

    /**
     * 保存 OCR 后的结构化结果。
     *
     * 注意：不再保存 OCR 原始文本，只保留结构化后的 JSON。
     */
    @Transactional
    public Report saveOcrResult(Long reportId, String ocrMarkdown, String structuredData) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found: " + reportId));

        report.setOcrMarkdown(ocrMarkdown);
        String orderedStructuredData = JsonTemplateOrderer.reorder(
                structuredData,
                ConfigManager.TEMPLATES.get(report.getReportType())
        );
        String maskedData = Desensitizer.autoMask(orderedStructuredData);
        report.setStructuredData(maskedData);

        ReportExtractor.ReportSummary summary = ReportExtractor.extract(maskedData, report.getReportType());
        report.setHospitalName(summary.hospital);
        report.setDepartment(summary.department);
        report.setDiagnosis(summary.diagnosis);

        return reportRepository.save(report);
    }

    /**
     * 仅保存结构化数据，适用于跳过 OCR 时的处理链。
     */
    @Transactional
    public Report saveStructuredData(Long reportId, String structuredData) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found: " + reportId));

        String orderedStructuredData = JsonTemplateOrderer.reorder(
                structuredData,
                ConfigManager.TEMPLATES.get(report.getReportType())
        );
        report.setStructuredData(Desensitizer.autoMask(orderedStructuredData));
        return reportRepository.save(report);
    }

    /**
     * 更新报告处理状态。
     */
    @Transactional
    public Report updateStatus(Long reportId, String status) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found: " + reportId));

        report.setStatus(status);
        return reportRepository.save(report);
    }

    /**
     * 根据 ID 查询报告。
     */
    public Report getById(Long reportId) {
        return reportRepository.findById(reportId).orElse(null);
    }

    /**
     * 保存 AI 报告解读结果。
     */
    @Transactional
    public Report saveReportSummary(Long reportId, String reportSummary) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found: " + reportId));

        String orderedSummary = JsonTemplateOrderer.reorder(
                reportSummary,
                Prompt.structureHashMap.get(report.getReportType())
        );
        report.setReportSummary(orderedSummary);
        return reportRepository.save(report);
    }
}
