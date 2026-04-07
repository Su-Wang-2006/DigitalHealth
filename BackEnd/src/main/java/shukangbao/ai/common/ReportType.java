package shukangbao.ai.common;

import java.util.HashMap;
import java.util.Map;

public class ReportType {

    public static final String DEFAULT_REPORT_TYPE = "\u68c0\u9a8c\u62a5\u544a";

    public static final String[] reportTypeList = new String[]{
            "\u5904\u65b9\u62a5\u544a",
            "\u68c0\u9a8c\u62a5\u544a",
            "\u51fa\u9662\u62a5\u544a",
            "\u68c0\u67e5\u62a5\u544a",
            "\u513f\u7ae5\u4fdd\u5065",
            "\u4f53\u68c0\u62a5\u544a",
            "\u95e8\u8bca\u62a5\u544a"
    };

    public static final Map<String, String> getReportTypePinyin = new HashMap<String, String>() {{
        put("\u5904\u65b9\u62a5\u544a", "cfbg");
        put("\u68c0\u9a8c\u62a5\u544a", "jybg");
        put("\u51fa\u9662\u62a5\u544a", "cybg");
        put("\u68c0\u67e5\u62a5\u544a", "jcbg");
        put("\u513f\u7ae5\u4fdd\u5065", "etbj");
        put("\u4f53\u68c0\u62a5\u544a", "tjbg");
        put("\u95e8\u8bca\u62a5\u544a", "mzbg");
    }};

    protected ReportType() {
    }

    public static int getReportTypeId(String reportType) {
        for (int i = 0; i < reportTypeList.length; i++) {
            if (reportTypeList[i].equals(reportType)) {
                return i;
            }
        }
        return -1;
    }
}
