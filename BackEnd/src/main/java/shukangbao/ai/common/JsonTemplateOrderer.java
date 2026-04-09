package shukangbao.ai.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class JsonTemplateOrderer {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private JsonTemplateOrderer() {
    }

    public static String reorder(String jsonText, String templateText) {
        if (isBlank(jsonText) || isBlank(templateText)) {
            return jsonText;
        }

        try {
            Object actual = OBJECT_MAPPER.readValue(jsonText, Object.class);
            Object template = OBJECT_MAPPER.readValue(templateText, Object.class);
            Object ordered = reorderValue(actual, template);
            return OBJECT_MAPPER.writeValueAsString(ordered);
        } catch (Exception ignored) {
            return jsonText;
        }
    }

    @SuppressWarnings("unchecked")
    private static Object reorderValue(Object actual, Object template) throws JsonProcessingException {
        if (actual instanceof Map<?, ?> actualMap && template instanceof Map<?, ?> templateMap) {
            LinkedHashMap<String, Object> ordered = new LinkedHashMap<>();

            for (Map.Entry<?, ?> entry : templateMap.entrySet()) {
                String key = String.valueOf(entry.getKey());
                if (actualMap.containsKey(key)) {
                    ordered.put(key, reorderValue(actualMap.get(key), entry.getValue()));
                }
            }

            for (Map.Entry<?, ?> entry : actualMap.entrySet()) {
                String key = String.valueOf(entry.getKey());
                if (!ordered.containsKey(key)) {
                    ordered.put(key, normalizeRemainingValue(entry.getValue()));
                }
            }
            return ordered;
        }

        if (actual instanceof List<?> actualList) {
            List<Object> orderedList = new ArrayList<>();
            Object itemTemplate = null;
            if (template instanceof List<?> templateList && !templateList.isEmpty()) {
                itemTemplate = templateList.get(0);
            }
            for (Object item : actualList) {
                orderedList.add(itemTemplate == null ? normalizeRemainingValue(item) : reorderValue(item, itemTemplate));
            }
            return orderedList;
        }

        return actual;
    }

    private static Object normalizeRemainingValue(Object value) throws JsonProcessingException {
        if (value instanceof Map<?, ?> || value instanceof List<?>) {
            return OBJECT_MAPPER.readValue(
                    OBJECT_MAPPER.writeValueAsString(value),
                    new TypeReference<Object>() {
                    }
            );
        }
        return value;
    }

    private static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }
}
