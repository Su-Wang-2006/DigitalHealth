package shukangbao.ai;

import java.util.Map;

@Deprecated
public class ReportType {

    public static final String DEFAULT_REPORT_TYPE = shukangbao.ai.common.ReportType.DEFAULT_REPORT_TYPE;
    public static final String[] reportTypeList = shukangbao.ai.common.ReportType.reportTypeList;
    public static final Map<String, String> getReportTypePinyin = shukangbao.ai.common.ReportType.getReportTypePinyin;

    private ReportType() {
    }

    public static int getReportTypeId(String reportType) {
        return shukangbao.ai.common.ReportType.getReportTypeId(reportType);
    }
}
