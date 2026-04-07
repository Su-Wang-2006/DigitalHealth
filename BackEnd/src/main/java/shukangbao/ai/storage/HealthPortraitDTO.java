package shukangbao.ai.storage;

import java.util.List;
import java.util.Map;

public class HealthPortraitDTO {
    private List<CategoryDTO> categories;

    public List<CategoryDTO> getCategories() {
        return categories;
    }

    public void setCategories(List<CategoryDTO> categories) {
        this.categories = categories;
    }

    public static class CategoryDTO {
        private String typeName;
        private String status;
        private List<Map<String, Object>> findings;

        public String getTypeName() {
            return typeName;
        }

        public void setTypeName(String typeName) {
            this.typeName = typeName;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public List<Map<String, Object>> getFindings() {
            return findings;
        }

        public void setFindings(List<Map<String, Object>> findings) {
            this.findings = findings;
        }
    }
}
