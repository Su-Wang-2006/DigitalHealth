package shukangbao.ai.database;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import shukangbao.ai.Desensitizer;

/**
 * 报告服务 - 处理OCR结果保存
 * 
 * 注意：所有存入数据库的文本数据都会自动进行敏感信息脱敏处理
 */
@Service
public class ReportService {

    @Autowired
    private ReportRepository reportRepository;

    /**
     * 保存OCR处理结果到报告
     * 
     * @param reportId       报告ID
     * @param structuredData Kimi结构化JSON（已脱敏）
     * @return 更新后的Report
     * 
     *         注意：不再保存OCR原文，只保存结构化后的JSON
     */
    @Transactional
    public Report saveOcrResult(Long reportId, String ocrMarkdown, String structuredData) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found: " + reportId));

        // 只保存结构化数据，不再保存OCR原文（节省空间，避免冗余）
        // report.setOcrMarkdown(...) // 已移除
        // 1. 先脱敏
        String maskedData = Desensitizer.autoMask(structuredData);
        report.setStructuredData(maskedData);

        // 2. 从脱敏后的数据中提取关键字段
        ReportExtractor.ReportSummary summary = ReportExtractor.extract(maskedData, report.getReportType());
        report.setHospitalName(summary.hospital);
        report.setDepartment(summary.department);
        report.setDiagnosis(summary.diagnosis);

        report.setStatus("completed");

        return reportRepository.save(report);
    }

    /**
     * 仅保存结构化数据（跳过OCR步骤时使用）
     */
    @Transactional
    public Report saveStructuredData(Long reportId, String structuredData) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found: " + reportId));

        // 敏感信息脱敏后再存储
        report.setStructuredData(Desensitizer.autoMask(structuredData));
        report.setStatus("completed");

        return reportRepository.save(report);
    }

    /**
     * 更新报告状态
     */
    @Transactional
    public Report updateStatus(Long reportId, String status) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found: " + reportId));

        report.setStatus(status);
        return reportRepository.save(report);
    }

    /**
     * 根据ID获取报告
     */
    public Report getById(Long reportId) {
        return reportRepository.findById(reportId).orElse(null);
    }

    /**
     * 保存AIrep单份报告解读结果
     * 
     * @param reportId      报告ID
     * @param reportSummary airep模块生成的单份报告解读
     * @return 更新后的Report
     */
    @Transactional
    public Report saveReportSummary(Long reportId, String reportSummary) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found: " + reportId));

        report.setReportSummary(reportSummary);
        return reportRepository.save(report);
    }
}