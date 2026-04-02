package shukangbao.ai.rag;

import org.json.JSONArray;
import org.json.JSONObject;
import shukangbao.ai.airep.DeepSeekClient;
import shukangbao.ai.airep.Message;

import java.util.List;

/**
 * 真正的向量RAG系统
 * 
 * 架构：Embedding → VectorStore → Search → Augment → Generate
 */
public class VectorRAG {

    private final VectorStore vectorStore;
    private static final int TOP_K = 3; // 检索最相似的3条
    private static final String KNOWLEDGE_PATH = "src/shukangbao/ai/rag/knowledge";

    public VectorRAG() {
        this.vectorStore = new VectorStore();
        initKnowledgeBase();
    }

    /**
     * 从文件加载知识库
     */
    private void initKnowledgeBase() {
        List<Document> documents = KnowledgeLoader.loadFromDirectory(KNOWLEDGE_PATH);

        for (Document doc : documents) {
            vectorStore.addDocument(doc.id, doc.content, doc.source);
        }

        System.out.println("[VectorRAG] 知识库初始化完成，共 " + vectorStore.size() + " 条文档");
    }

    /**
     * RAG问答主入口
     */
    public JSONObject ask(String question) {
        System.out.println("[VectorRAG] 用户问题: " + question);

        // 向量检索
        List<Document> retrieved = vectorStore.search(question, TOP_K);
        System.out.println("[VectorRAG] 检索到 " + retrieved.size() + " 条相关文档");

        // 构建上下文
        StringBuilder context = new StringBuilder();
        JSONArray sources = new JSONArray();
        for (Document doc : retrieved) {
            context.append("【").append(doc.source).append("】\n");
            context.append(doc.content).append("\n\n");
            sources.put(doc.source);
        }

        // 构建增强Prompt
        String systemPrompt = "你是专业的医疗健康助手。请严格基于以下参考资料回答用户问题。\n" +
                "回答时请引用资料来源。如果资料中没有相关信息，请明确告知用户。\n\n" +
                "【参考资料】\n" + context;

        // 调用LLM生成
        DeepSeekClient client = new DeepSeekClient();
        client.addMessageToHistory(new Message("system", systemPrompt));
        client.addMessageToHistory(new Message("user", question));
        String response = client.sendRequest();

        // 封装返回结果
        JSONObject result = new JSONObject(response);
        result.put("retrieved_sources", sources);
        result.put("retrieved_count", retrieved.size());

        return result;
    }

    /**
     * 手动添加知识（用于以后扩展）
     */
    public void addKnowledge(String id, String content, String source) {
        vectorStore.addDocument(id, content, source);
        System.out.println("[VectorRAG] 新增知识: " + id);
    }

    // 测试入口
    public static void main(String[] args) {
        VectorRAG rag = new VectorRAG();

        JSONObject r1 = rag.ask("我血压有点高，平时生活中要注意什么？");
        System.out.println(r1.toString(2));

        System.out.println("\n========== 测试2: 血糖相关 ==========");
        JSONObject r2 = rag.ask("糖尿病人应该怎么吃饭？");
        System.out.println(r2.toString(2));
    }
}
