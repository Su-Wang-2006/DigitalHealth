package shukangbao.ai;

import java.util.HashMap;
import java.util.Map;

public class ReportType {

    public static final String DEFAULT_REPORT_TYPE = "检验报告";

    public static final String[] reportTypeList = new String[]{
            "处方报告",
            "检验报告",
            "出院报告",
            "检查报告",
            "儿童保健",
            "体检报告",
            "门诊报告"
    };

    public static final Map<String, String> getReportTypePinyin = new HashMap<String, String>() {{
        put("处方报告", "cfbg");
        put("检验报告", "jybg");
        put("出院报告", "cybg");
        put("检查报告", "jcbg");
        put("儿童保健", "etbj");
        put("体检报告", "tjbg");
        put("门诊报告", "mzbg");
    }};

    public static int getReportTypeId(String reportType) {
        for (int i = 0; i < reportTypeList.length; i++) {
            if (reportTypeList[i].equals(reportType)) {
                return i;
            }
        }
        return -1;
    }
}
