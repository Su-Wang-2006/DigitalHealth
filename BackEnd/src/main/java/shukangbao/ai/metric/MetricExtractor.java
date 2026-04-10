package shukangbao.ai.metric;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MetricExtractor {

    private static final String METRIC_JSON_PATH = "shukangbao/ai/metric/resources/metric_names.json";
    private static final List<String> PROJECT_NAME_KEYS = List.of("项目名称", "检验项目", "指标名称", "项目", "名称");
    private static final List<String> RESULT_KEYS = List.of("结果", "检测结果", "结果值", "数值", "值");
    private static final List<String> UNIT_KEYS = List.of("单位", "结果单位", "检测单位");
    private static final String BLOOD_PRESSURE_NAME = "\u8840\u538b";
    private static final String SYSTOLIC_PRESSURE_NAME = "\u6536\u7f29\u538b";
    private static final String DIASTOLIC_PRESSURE_NAME = "\u8212\u5f20\u538b";
    private static final Pattern NUMBER_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)");
    private static final Pattern UNIT_PATTERN = Pattern.compile(
            "^\\s*([^\\s()\\uFF08\\uFF09,\\uFF0C;\\uFF1B]+)"
    );

    private static volatile MetricNameIndex cachedIndex;
    private static final java.util.logging.Logger logger =
            java.util.logging.Logger.getLogger(MetricExtractor.class.getName());

    public List<MetricValue> extractFromJsonString(String jsonText) {
        if (jsonText == null || jsonText.trim().isEmpty()) {
            return Collections.emptyList();
        }

        JSONObject root;
        try {
            root = new JSONObject(jsonText);
        } catch (Exception e) {
            return Collections.emptyList();
        }

        return extractFromJson(root);
    }

    public List<MetricValue> extractFromJson(JSONObject root) {
        if (root == null) {
            return Collections.emptyList();
        }

        MetricNameIndex index = loadMetricIndex();
        if (index.isEmpty()) {
            logger.info("[MetricExtractor] metric name index is empty");
            return Collections.emptyList();
        }

        List<MetricValue> results = new ArrayList<>();
        Deque<Object> stack = new ArrayDeque<>();
        stack.push(root);

        while (!stack.isEmpty()) {
            Object node = stack.pop();
            if (node instanceof JSONObject) {
                JSONObject obj = (JSONObject) node;
                results.addAll(extractMetricFromObject(index, obj));
                for (String key : obj.keySet()) {
                    Object val = obj.get(key);
                    String matchedName = index.matchName(key);
                    if (matchedName != null) {
                        results.addAll(buildValuesFromPair(matchedName, val));
                    }
                    if (val instanceof JSONObject || val instanceof JSONArray) {
                        stack.push(val);
                    }
                }
            } else if (node instanceof JSONArray) {
                JSONArray arr = (JSONArray) node;
                for (int i = 0; i < arr.length(); i++) {
                    Object val = arr.get(i);
                    if (val instanceof JSONObject || val instanceof JSONArray) {
                        stack.push(val);
                    }
                }
            }
        }

        return results;
    }

    private List<MetricValue> extractMetricFromObject(MetricNameIndex index, JSONObject obj) {
        String rawMetricName = findStringValue(obj, PROJECT_NAME_KEYS);
        String rawMetricResult = findStringValue(obj, RESULT_KEYS);
        if (rawMetricName == null || rawMetricResult == null) {
            return Collections.emptyList();
        }

        String metricName = index.matchName(rawMetricName);
        if (metricName == null) {
            return Collections.emptyList();
        }

        String metricUnit = findStringValue(obj, UNIT_KEYS);
        return buildValuesFromPair(metricName, rawMetricResult, metricUnit);
    }

    private List<MetricValue> buildValuesFromPair(String metricName, Object val) {
        return buildValuesFromPair(metricName, val, null);
    }

    private List<MetricValue> buildValuesFromPair(String metricName, Object val, String explicitUnit) {
        if (val == null) {
            return Collections.emptyList();
        }
        String value = val.toString();
        if (value.trim().isEmpty()) {
            return Collections.emptyList();
        }

        if (BLOOD_PRESSURE_NAME.equals(metricName)) {
            return buildBloodPressureValues(value);
        }

        MetricValue mv = buildNumericMetricValue(metricName, value, explicitUnit);
        if (mv == null) {
            logger.info("[MetricExtractor] skip non-numeric metric: " + metricName + ", value=" + value);
            return Collections.emptyList();
        }
        return Collections.singletonList(mv);
    }

    private List<MetricValue> buildBloodPressureValues(String rawValue) {
        List<String> numbers = extractNumbers(rawValue);
        if (numbers.size() < 2) {
            logger.info("[MetricExtractor] skip blood pressure value=" + rawValue);
            return Collections.emptyList();
        }

        String first = numbers.get(0);
        String second = numbers.get(1);

        double firstValue = parseNumber(first);
        double secondValue = parseNumber(second);
        if (Double.isNaN(firstValue) || Double.isNaN(secondValue)) {
            logger.info("[MetricExtractor] invalid blood pressure value=" + rawValue);
            return Collections.emptyList();
        }

        String systolic = firstValue >= secondValue ? first : second;
        String diastolic = firstValue >= secondValue ? second : first;

        List<MetricValue> values = new ArrayList<>(2);
        values.add(buildMetricValue(SYSTOLIC_PRESSURE_NAME, systolic, "mmHg"));
        values.add(buildMetricValue(DIASTOLIC_PRESSURE_NAME, diastolic, "mmHg"));
        return values;
    }

    private List<String> extractNumbers(String text) {
        List<String> numbers = new ArrayList<>();
        Matcher matcher = NUMBER_PATTERN.matcher(text);
        while (matcher.find()) {
            numbers.add(matcher.group(1));
        }
        return numbers;
    }

    private double parseNumber(String text) {
        try {
            return Double.parseDouble(text);
        } catch (Exception e) {
            return Double.NaN;
        }
    }

    private MetricValue buildNumericMetricValue(String metricName, String rawValue, String explicitUnit) {
        Matcher matcher = NUMBER_PATTERN.matcher(rawValue);
        if (!matcher.find()) {
            return null;
        }

        String numericValue = matcher.group(1);
        String unit = explicitUnit == null || explicitUnit.trim().isEmpty()
                ? extractUnit(rawValue, matcher.end())
                : explicitUnit.trim();
        return buildMetricValue(metricName, numericValue, unit);
    }

    private String findStringValue(JSONObject obj, List<String> candidates) {
        for (String key : candidates) {
            if (!obj.has(key)) {
                continue;
            }
            Object value = obj.get(key);
            if (value == null) {
                continue;
            }
            String text = value.toString().trim();
            if (!text.isEmpty() && !"null".equalsIgnoreCase(text)) {
                return text;
            }
        }
        return null;
    }

    private String extractUnit(String rawValue, int numberEndIndex) {
        if (rawValue == null || numberEndIndex >= rawValue.length()) {
            return null;
        }

        String tail = rawValue.substring(numberEndIndex);
        Matcher unitMatcher = UNIT_PATTERN.matcher(tail);
        if (!unitMatcher.find()) {
            return null;
        }

        String unit = unitMatcher.group(1).trim();
        return unit.isEmpty() ? null : unit;
    }

    private MetricValue buildMetricValue(String metricName, String metricValue, String metricUnit) {
        MetricValue mv = new MetricValue();
        mv.metricName = metricName;
        mv.metricValue = metricValue;
        mv.metricUnit = metricUnit;
        return mv;
    }

    private MetricNameIndex loadMetricIndex() {
        MetricNameIndex local = cachedIndex;
        if (local != null) {
            return local;
        }

        synchronized (MetricExtractor.class) {
            if (cachedIndex != null) {
                return cachedIndex;
            }
            cachedIndex = MetricNameIndex.load(METRIC_JSON_PATH);
            return cachedIndex;
        }
    }

    public static class MetricValue {
        public String metricName;
        public String metricValue;
        public String metricUnit;
    }

    private static class MetricNameIndex {
        private final Map<String, String> normalizedToName;

        private MetricNameIndex(Map<String, String> normalizedToName) {
            this.normalizedToName = normalizedToName;
        }

        boolean isEmpty() {
            return normalizedToName.isEmpty();
        }

        String matchName(String raw) {
            if (raw == null) {
                return null;
            }
            String key = normalize(raw);
            return normalizedToName.get(key);
        }

        static MetricNameIndex load(String... paths) {
            String content = null;
            String resolvedPath = null;
            for (String path : paths) {
                content = readAll(path);
                if (content != null && !content.trim().isEmpty()) {
                    resolvedPath = path;
                    break;
                }
            }
            if (content == null || resolvedPath == null) {
                return new MetricNameIndex(Collections.emptyMap());
            }

            content = content.trim();
            if (content.startsWith("{") || content.startsWith("[")) {
                return loadFromJson(content);
            }

            Set<String> names = new HashSet<>();
            try (InputStream is = MetricExtractor.class.getClassLoader().getResourceAsStream(resolvedPath)) {
                if (is == null) {
                    return new MetricNameIndex(Collections.emptyMap());
                }
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        String trimmed = line.trim();
                        if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                            continue;
                        }
                        names.add(trimmed);
                    }
                }
            } catch (Exception e) {
                return new MetricNameIndex(Collections.emptyMap());
            }

            return new MetricNameIndex(buildIndex(names));
        }

        private static MetricNameIndex loadFromJson(String content) {
            try {
                Map<String, String> map = new HashMap<>();
                if (content.startsWith("[")) {
                    JSONArray arr = new JSONArray(content);
                    for (int i = 0; i < arr.length(); i++) {
                        Object item = arr.get(i);
                        collectNamesFromJsonValue(item, map);
                    }
                } else {
                    JSONObject obj = new JSONObject(content);
                    for (String key : obj.keySet()) {
                        Object val = obj.get(key);
                        collectNamesFromJsonValue(val, map);
                    }
                }
                return new MetricNameIndex(map);
            } catch (Exception e) {
                return new MetricNameIndex(Collections.emptyMap());
            }
        }

        private static void collectNamesFromJsonValue(Object val, Map<String, String> map) {
            if (val == null) {
                return;
            }
            if (val instanceof String) {
                addName(map, (String) val, (String) val);
                return;
            }
            if (val instanceof JSONObject) {
                JSONObject obj = (JSONObject) val;
                String name = obj.optString("\u6307\u6807\u540d\u79f0", null);
                if (name == null || name.isEmpty()) {
                    name = obj.optString("name", null);
                }
                if (name != null && !name.isEmpty()) {
                    addName(map, name, name);
                }
                if (obj.has("\u540c\u4e49\u8bcd")) {
                    Object syn = obj.get("\u540c\u4e49\u8bcd");
                    if (syn instanceof JSONArray) {
                        JSONArray arr = (JSONArray) syn;
                        for (int i = 0; i < arr.length(); i++) {
                            Object s = arr.get(i);
                            if (s instanceof String) {
                                addName(map, (String) s, name);
                            }
                        }
                    }
                }
                if (obj.has("aliases")) {
                    Object syn = obj.get("aliases");
                    if (syn instanceof JSONArray) {
                        JSONArray arr = (JSONArray) syn;
                        for (int i = 0; i < arr.length(); i++) {
                            Object s = arr.get(i);
                            if (s instanceof String) {
                                addName(map, (String) s, name);
                            }
                        }
                    }
                }
                return;
            }
            if (val instanceof JSONArray) {
                JSONArray arr = (JSONArray) val;
                for (int i = 0; i < arr.length(); i++) {
                    collectNamesFromJsonValue(arr.get(i), map);
                }
            }
        }

        private static Map<String, String> buildIndex(Set<String> names) {
            Map<String, String> map = new HashMap<>();
            for (String name : names) {
                addName(map, name, name);
            }
            return map;
        }

        private static void addName(Map<String, String> map, String sourceName, String canonicalName) {
            if (sourceName == null || canonicalName == null) {
                return;
            }
            String norm = normalize(sourceName);
            if (!norm.isEmpty()) {
                map.put(norm, canonicalName);
            }
        }

        private static String normalize(String s) {
            if (s == null) {
                return "";
            }
            String t = s.trim().toLowerCase(Locale.ROOT);
            t = t.replace("\uFEFF", "")
                 .replace("\u00A0", "")
                 .replace("\u200B", "");
            t = t.replaceAll("\\s+", "");
            return t;
        }

        private static String readAll(String path) {
            try (InputStream is = MetricExtractor.class.getClassLoader().getResourceAsStream(path)) {
                if (is == null) {
                    return null;
                }
                StringBuilder sb = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line).append('\n');
                    }
                }
                return sb.toString();
            } catch (Exception e) {
                return null;
            }
        }
    }
}
