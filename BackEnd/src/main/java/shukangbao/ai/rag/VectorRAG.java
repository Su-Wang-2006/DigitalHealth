package shukangbao.ai.rag;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;
import java.util.logging.Logger;

public class VectorRAG {

    private static final Logger LOGGER = Logger.getLogger(VectorRAG.class.getName());
    private static final int TOP_K = 3;
    private static final String KNOWLEDGE_PATH = "src/main/java/shukangbao/ai/rag/knowledge";

    private final VectorStore vectorStore;

    public VectorRAG() {
        this.vectorStore = new VectorStore();
        initKnowledgeBase();
    }

    private void initKnowledgeBase() {
        List<Document> documents = KnowledgeLoader.loadFromDirectory(KNOWLEDGE_PATH);
        for (Document doc : documents) {
            vectorStore.addDocument(doc.id, doc.content, doc.source);
        }
        LOGGER.info("[VectorRAG] knowledge base initialized, total documents: " + vectorStore.size());
    }

    public JSONObject ask(String question) {
        LOGGER.info("[VectorRAG] 用户问题: " + question);

        List<Document> retrieved = vectorStore.search(question, TOP_K);
        LOGGER.info("[VectorRAG] 检索到 " + retrieved.size() + " 条相关文档");

        StringBuilder context = new StringBuilder();
        JSONArray sources = new JSONArray();
        for (Document doc : retrieved) {
            context.append("[来源] ").append(doc.source).append("\n");
            context.append(doc.content).append("\n\n");
            sources.put(doc.source);
        }

        JSONObject result = new JSONObject();
        result.put("data", context.toString().trim());
        result.put("retrieved_sources", sources);
        result.put("retrieved_count", retrieved.size());
        return result;
    }

    public void addKnowledge(String id, String content, String source) {
        vectorStore.addDocument(id, content, source);
        LOGGER.info("[VectorRAG] 新增知识: " + id);
    }
}
