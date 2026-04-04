package shukangbao.ai.aiprof;

import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class Knowledge {
    private static final Logger LOGGER = Logger.getLogger(Knowledge.class.getName());

    public static final Map<String, Object> ORGAN_DICTIONARY = new HashMap<>();
    public static final Map<String, Object> PROJECT_DICTIONARY = new HashMap<>();
    public static final Map<String, Object> INDEX_DICTIONARY = new HashMap<>();
    public static final Map<String, Object> FIXED_DICTIONARY = new HashMap<>();

    private static final String ORGAN_MAPPING_DIR = "./data/映射知识库/多项指标映射/器官映射";
    private static final String PROJECT_MAPPING_FILE = "./data/映射知识库/多项指标映射/名称映射/项目名称.json";
    private static final String INDEX_MAPPING_FILE = "./data/映射知识库/多项指标映射/名称映射/指标名称.json";
    private static final String FIXED_MAPPING_FILE = "./data/映射知识库/固定标题映射/固定标题.json";

    static {
        File workingDirectory = new File(".");
        LOGGER.info("当前工作目录: " + workingDirectory.getAbsolutePath());
        readOrganDictionary(ORGAN_MAPPING_DIR);
        readProjectDictionary(PROJECT_MAPPING_FILE);
        readIndexDictionary(INDEX_MAPPING_FILE);
        readFixedDictionary(FIXED_MAPPING_FILE);
    }

    private static void readOrganDictionary(String path) {
        LOGGER.info("加载器官映射目录: " + path);
        File root = new File(path);
        File[] directories = root.listFiles(File::isDirectory);
        if (directories == null) {
            LOGGER.warning("[Knowledge] 器官映射目录不存在或不可读: " + root.getAbsolutePath());
            return;
        }

        for (File dir : directories) {
            File[] files = dir.listFiles(File::isFile);
            if (files == null) {
                continue;
            }
            for (File file : files) {
                Map<String, Object> data = Input.loadJson(file.getAbsolutePath());
                String projectName = file.getName().substring(0, file.getName().lastIndexOf('.'));
                for (String key : data.keySet()) {
                    ORGAN_DICTIONARY.put(projectName + '$' + key, data.get(key));
                }
            }
        }
    }

    private static void readProjectDictionary(String path) {
        Map<String, Object> data = Input.loadJson(path);
        for (String key : data.keySet()) {
            PROJECT_DICTIONARY.put(key, data.get(key));
        }
    }

    private static void readIndexDictionary(String path) {
        Map<String, Object> data = Input.loadJson(path);
        for (String key : data.keySet()) {
            INDEX_DICTIONARY.put(key, data.get(key));
        }
    }

    private static void readFixedDictionary(String path) {
        Map<String, Object> data = Input.loadJson(path);
        for (String key : data.keySet()) {
            FIXED_DICTIONARY.put(key, data.get(key));
        }
    }

    @SuppressWarnings({"CollectionsToArray", "LoggerStringConcat"})
    public static void queryOrgan(List<Map<String, Map<String, Object>>> ext, List<LabelResult> organMap) {
        for (Map<String, Map<String, Object>> sub : ext) {
            Map<String, Object> indicator = sub.values().iterator().next();
            Object rawProjectName = indicator.get("项目名称");
            if (rawProjectName == null) {
                LOGGER.warning("[Knowledge] 缺少项目名称，跳过本条指标: " + indicator);
                continue;
            }

            String projectName = rawProjectName.toString().trim();
            if (projectName.isEmpty()) {
                LOGGER.warning("[Knowledge] 项目名称为空，跳过本条指标: " + indicator);
                continue;
            }

            String[] parts = projectName.split("\\$");
            if (parts.length < 2) {
                LOGGER.warning("[Knowledge] 项目名称格式不符合预期，跳过本条指标: " + projectName);
                continue;
            }

            if (!INDEX_DICTIONARY.containsKey(parts[1])) {
                LOGGER.severe(ResponseCodes.getMessage(ResponseCodes.E7001) + " " + parts[1]);
                continue;
            }
            parts[1] = INDEX_DICTIONARY.get(parts[1]).toString();

            String mappedProjectName = parts[0] + '$' + parts[1];
            indicator.put("项目名称", mappedProjectName);

            List<String> relatedOrgans = new ArrayList<>();
            if (!ORGAN_DICTIONARY.containsKey(mappedProjectName)) {
                LOGGER.severe(ResponseCodes.getMessage(ResponseCodes.E7002) + " " + mappedProjectName);
            } else {
                relatedOrgans = (ArrayList<String>) ORGAN_DICTIONARY.get(mappedProjectName);
            }

            String key = sub.keySet().iterator().next();
            JSONObject jsonValue = new JSONObject(indicator);
            for (String organ : relatedOrgans) {
                AddUtils.addResult(organ, key, jsonValue, organMap);
            }
        }
    }
}
