package shukangbao.ai.rag;

/**
 * 文档对象 - 存储原文和对应向量
 */
public class Document {
    public String id;
    public String content;
    public String source;
    public double[] vector;

    public Document(String id, String content, String source) {
        this.id = id;
        this.content = content;
        this.source = source;
    }
}
