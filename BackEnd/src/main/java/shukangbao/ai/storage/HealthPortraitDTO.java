package shukangbao.ai.storage;

import java.util.List;

public class HealthPortraitDTO {
    private List<CategoryDTO> categories;

    public List<CategoryDTO> getCategories() { return categories; }
    public void setCategories(List<CategoryDTO> categories) { this.categories = categories; }

    public static class CategoryDTO {
        private String typeName;
        private String status;
        private List<Object> findings; // 修改点：使用 Object 避免字符串转义（斜杠）

        public String getTypeName() { return typeName; }
        public void setTypeName(String typeName) { this.typeName = typeName; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public List<Object> getFindings() { return findings; }
        public void setFindings(List<Object> findings) { this.findings = findings; }
    }
}