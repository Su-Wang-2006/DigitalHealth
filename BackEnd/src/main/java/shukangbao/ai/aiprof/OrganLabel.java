package shukangbao.ai.aiprof;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

public class OrganLabel {
    private static final Logger LOGGER = Logger.getLogger(OrganLabel.class.getName());

    public static String reportTime = "";

    public static List<LabelResult> classify(JSONObject jsonData, String reportType) {
        List<LabelResult> organMap = new ArrayList<>();

        if (reportType.equals("体检报告")) {
            TiJianProcessor.process(jsonData, organMap);
        } else {
            AIProcessor.process(jsonData, reportType, organMap);
        }

        LOGGER.info(() -> "[OrganLabel] 已识别器官数: " + organMap.size());
        return organMap;
    }
}
