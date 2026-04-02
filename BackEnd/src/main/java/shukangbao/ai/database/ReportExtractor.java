package shukangbao.ai.database;

import org.json.JSONObject;

/**
 * 报告关键字段提取工具类
 */
public class ReportExtractor {

    public static class ReportSummary {
        public String hospital;
        public String department;
        public String diagnosis;

        public ReportSummary(String hospital, String department, String diagnosis) {
            this.hospital = hospital;
            this.department = department;
            this.diagnosis = diagnosis;
        }
    }

    /**
     * 从结构化JSON中提取关键信息
     */
    public static ReportSummary extract(String jsonStr, String reportType) {
        String hospital = "";
        String department = "";
        String diagnosis = "";

        try {
            JSONObject json = new JSONObject(jsonStr);
            JSONObject baseInfo = json.optJSONObject("基础信息");
            if (baseInfo == null)
                baseInfo = new JSONObject();

            // 1. 提取医院 (不同模板字段名不同)
            hospital = baseInfo.optString("医院",
                    baseInfo.optString("医疗机构",
                            baseInfo.optString("医院机构",
                                    baseInfo.optString("体检机构", ""))));

            // 2. 提取科室
            department = baseInfo.optString("科室", "");

            // 3. 提取诊断/结论
            if ("检查报告".equals(reportType)) {
                diagnosis = json.optString("检查结论", json.optString("检查所见", ""));
            } else if ("门诊报告".equals(reportType)) {
                JSONObject treatment = json.optJSONObject("诊疗");
                if (treatment != null) {
                    diagnosis = treatment.optString("诊断", "");
                }
            } else if ("体检报告".equals(reportType)) {
                diagnosis = json.optString("总检结论", "");
            } else {
                // 检验报告等通常没有单一诊断，留空
                diagnosis = "";
            }

        } catch (Exception e) {
            // 解析失败时返回空字符串，不影响主流程
            System.err.println("Failed to extract report summary: " + e.getMessage());
        }

        return new ReportSummary(hospital, department, diagnosis);
    }
}
