package shukangbao.ai.rag;

import java.util.*;

/**
 * 内存向量存储 - 支持相似度搜索
 */
public class VectorStore {

    private final List<Document> documents = new ArrayList<>();
    private final EmbeddingClient embedder = new EmbeddingClient();

    /**
     * 添加文档到向量库
     */
    public void addDocument(String id, String content, String source) {
        Document doc = new Document(id, content, source);
        doc.vector = embedder.embed(content);
        documents.add(doc);
    }

    /**
     * 向量相似度搜索 - 返回最相似的Top-K文档
     */
    public List<Document> search(String query, int topK) {
        double[] queryVector = embedder.embed(query);

        // 计算所有文档的相似度
        List<Map.Entry<Document, Double>> scored = new ArrayList<>();
        for (Document doc : documents) {
            double score = EmbeddingClient.cosineSimilarity(queryVector, doc.vector);
            scored.add(new AbstractMap.SimpleEntry<>(doc, score));
        }

        // 按相似度降序排序
        scored.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        // 返回Top-K
        List<Document> results = new ArrayList<>();
        for (int i = 0; i < Math.min(topK, scored.size()); i++) {
            results.add(scored.get(i).getKey());
        }
        return results;
    }

    /**
     * 获取文档数量
     */
    public int size() {
        return documents.size();
    }
}
