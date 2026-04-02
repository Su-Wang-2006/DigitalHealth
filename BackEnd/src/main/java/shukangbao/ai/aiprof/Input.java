package shukangbao.ai.aiprof;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;
import org.json.JSONTokener;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Input {

    private static final Logger LOGGER = Logger.getLogger(Input.class.getName());

    @SuppressWarnings("LoggerStringConcat")
    public static Map<String, Object> loadJson(String filePath){
        try {
            ObjectMapper mapper = new ObjectMapper();
            return mapper.readValue(new File(filePath), Map.class);
        } catch (IOException e) {
            LOGGER.warning("加载JSON文件失败: " + e.getMessage());
            return new HashMap<>();
        }
    }

    @SuppressWarnings("LoggerStringConcat")
    public static JSONObject readJson(String filePath) {
        try (InputStreamReader reader = new InputStreamReader(new FileInputStream(filePath), StandardCharsets.UTF_8)) {
            JSONTokener tokener = new JSONTokener(reader);
            JSONObject jsonData = new JSONObject(tokener);

            return jsonData;
        } catch (IOException e) {
            LOGGER.warning("读取JSON文件失败: " + e.getMessage());
            return new JSONObject();
        }
    }
}