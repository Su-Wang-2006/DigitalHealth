package shukangbao.ai.aiprof;

import org.json.JSONObject;
import java.util.logging.Logger;

public class TimeCalculate {
    private static final Logger LOGGER = Logger.getLogger(TimeCalculate.class.getName());

    public static String calc(JSONObject jsonData) {
        try {
            JSONObject message = jsonData.optJSONObject("基础信息");
            if (message == null) {
                LOGGER.severe("结构化JSON中缺少'基础信息'，无法提取时间");
                return "unknown";
            }

            JSONObject time = message.optJSONObject("时间");
            if (time == null) {
                LOGGER.severe("结构化JSON中缺少'基础信息.时间'，无法提取时间");
                return "unknown";
            }

            String year = String.valueOf(time.opt("年") != null ? time.opt("年") : "");
            String month = String.valueOf(time.opt("月") != null ? time.opt("月") : "");
            String day = String.valueOf(time.opt("日") != null ? time.opt("日") : "");
            String hour = String.valueOf(time.opt("时") != null ? time.opt("时") : "");
            String minute = String.valueOf(time.opt("分") != null ? time.opt("分") : "");
            String second = String.valueOf(time.opt("秒") != null ? time.opt("秒") : "");

            return year + month + day + hour + minute + second;
        } catch (Exception e) {
            LOGGER.severe("时间解析失败: " + e.getMessage());
            return "unknown";
        }
    }
}