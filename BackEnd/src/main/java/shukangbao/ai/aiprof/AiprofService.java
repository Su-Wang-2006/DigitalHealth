package shukangbao.ai.aiprof;

import org.json.JSONObject;
import shukangbao.ai.database.Report;
import shukangbao.ai.database.ReportRepository;

import java.util.List;
import java.util.logging.Logger;

/**
 * aiprof服务类
 * 
 * 封装器官分类和健康分析的调用逻辑，支持两种数据来源模式。
 */
public class AiprofService {

    private static final Logger LOGGER = Logger.getLogger(AiprofService.class.getName());

    /**
     * 模式1：从内存处理（Kimi返回的JSON直接传入）
     * 
     * @param structuredJson Kimi返回的结构化JSON字符串
     * @param reportType     报告类型（体检报告、检验报告等）
     * @return 健康分析结果JSON，失败返回null
     */
    public static JSONObject analyzeFromMemory(String structuredJson, String reportType) {
        LOGGER.info("[MODE: MEMORY] 开始分析报告, 类型: " + reportType);

        try {
            JSONObject jsonData = new JSONObject(structuredJson);

            // Step 1: 器官分类
            List<LabelResult> organResults = OrganLabel.classify(jsonData, reportType);
            LOGGER.info("识别到 " + organResults.size() + " 个器官");

            if (organResults.isEmpty()) {
                LOGGER.warning("未识别到任何器官，跳过健康分析");
                return new JSONObject().put("status", "no_organs_found");
            }

            // Step 2: 健康分析
            JSONObject healthReport = HealthAnalyzer.analysis(organResults);
            LOGGER.info("健康分析完成");

            return healthReport;

        } catch (Exception e) {
            LOGGER.severe("分析失败: " + e.getMessage());
            return null;
        }
    }

    /**
     * 模式2：从数据库读取并处理
     * 
     * @param reportId         报告ID
     * @param reportRepository 数据库仓库
     * @return 健康分析结果JSON，失败返回null
     */
    public static JSONObject analyzeFromDatabase(Long reportId, ReportRepository reportRepository) {
        LOGGER.info("[MODE: DATABASE] 从数据库读取报告, ID: " + reportId);

        try {
            // 从数据库读取
            Report report = reportRepository.findById(reportId).orElse(null);
            if (report == null) {
                LOGGER.severe("报告不存在: " + reportId);
                return null;
            }

            String structuredJson = report.getStructuredData();
            if (structuredJson == null || structuredJson.isEmpty()) {
                LOGGER.severe("报告结构化数据为空: " + reportId);
                return null;
            }

            String reportType = report.getReportType();

            // 调用统一分析逻辑
            return analyzeFromMemory(structuredJson, reportType);

        } catch (Exception e) {
            LOGGER.severe("数据库读取失败: " + e.getMessage());
            return null;
        }
    }

    /**
     * 自动选择模式进行分析
     * 
     * 根据 AiprofConfig.getMode() 自动选择：
     * - MODE_MEMORY: 使用传入的JSON直接分析
     * - MODE_DATABASE: 从数据库读取后分析
     * 
     * @param structuredJson   JSON字符串（MODE_MEMORY时使用）
     * @param reportType       报告类型
     * @param reportId         报告ID（MODE_DATABASE时使用）
     * @param reportRepository 数据库仓库（MODE_DATABASE时使用）
     * @return 健康分析结果
     */
    public static JSONObject analyze(
            String structuredJson,
            String reportType,
            Long reportId,
            ReportRepository reportRepository) {

        int mode = AiprofConfig.getMode();
        LOGGER.info("当前处理模式: " + AiprofConfig.getModeName());

        switch (mode) {
            case AiprofConfig.MODE_MEMORY:
                return analyzeFromMemory(structuredJson, reportType);

            case AiprofConfig.MODE_DATABASE:
                return analyzeFromDatabase(reportId, reportRepository);

            default:
                LOGGER.severe("未知模式: " + mode);
                return null;
        }
    }
}
