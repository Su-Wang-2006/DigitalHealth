package shukangbao.ai.rag;

import org.json.JSONArray;
import org.json.JSONObject;
import shukangbao.ai.airep.DeepSeekClient;
import shukangbao.ai.airep.Message;

import java.util.List;
import java.util.logging.Logger;

/**
 * 向量 RAG 系统。
 */
public class VectorRAG {

    private static final Logger LOGGER = Logger.getLogger(VectorRAG.class.getName());
    private static final int TOP_K = 3;
    private static final String KNOWLEDGE_PATH = "src/shukangbao/ai/rag/knowledge";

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
        LOGGER.info("[VectorRAG] 知识库初始化完成，共 " + vectorStore.size() + " 条文档");
    }

    public JSONObject ask(String question) {
        LOGGER.info("[VectorRAG] 用户问题: " + question);

        List<Document> retrieved = vectorStore.search(question, TOP_K);
        LOGGER.info("[VectorRAG] 检索到 " + retrieved.size() + " 条相关文档");

        StringBuilder context = new StringBuilder();
        JSONArray sources = new JSONArray();
        for (Document doc : retrieved) {
            context.append("【").append(doc.source).append("】\n");
            context.append(doc.content).append("\n\n");
            sources.put(doc.source);
        }

        String systemPrompt = "你是专业的医疗健康助手。请严格基于以下参考资料回答用户问题。\n"
                + "回答时请引用资料来源。如果资料中没有相关信息，请明确告知用户。\n\n"
                + "【参考资料】\n" + context;

        DeepSeekClient client = new DeepSeekClient();
        client.addMessageToHistory(new Message("system", systemPrompt));
        client.addMessageToHistory(new Message("user", question));
        String response = client.sendRequest();

        JSONObject result = new JSONObject(response);
        result.put("retrieved_sources", sources);
        result.put("retrieved_count", retrieved.size());
        return result;
    }

    public void addKnowledge(String id, String content, String source) {
        vectorStore.addDocument(id, content, source);
        LOGGER.info("[VectorRAG] 新增知识: " + id);
    }

    public static void main(String[] args) {
        VectorRAG rag = new VectorRAG();
        JSONObject r1 = rag.ask("我血压有点高，平时生活中要注意什么？");
        LOGGER.info(r1.toString(2));

        LOGGER.info("========== 测试2: 血糖相关 ==========");
        JSONObject r2 = rag.ask("糖尿病人应该怎么吃饭？");
        LOGGER.info(r2.toString(2));
    }
}
