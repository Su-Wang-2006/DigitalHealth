package shukangbao.ai.rag;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * 知识库加载器
 * 
 * 从文件加载医疗知识，切分成段落，导入向量库
 */
public class KnowledgeLoader {

    private static final int CHUNK_SIZE = 300; // 每段最大字符数
    private static final int CHUNK_OVERLAP = 50; // 段落重叠字符数

    /**
     * 从目录加载所有知识文件
     */
    public static List<Document> loadFromDirectory(String dirPath) {
        List<Document> documents = new ArrayList<>();
        File dir = new File(dirPath);

        if (!dir.exists() || !dir.isDirectory()) {
            System.out.println("[KnowledgeLoader] 目录不存在: " + dirPath);
            return documents;
        }

        File[] files = dir.listFiles((d, name) -> name.endsWith(".txt") || name.endsWith(".md"));
        if (files == null)
            return documents;

        for (File file : files) {
            List<Document> chunks = loadAndChunk(file);
            documents.addAll(chunks);
            System.out.println("[KnowledgeLoader] 加载 " + file.getName() + " -> " + chunks.size() + " 段");
        }

        System.out.println("[KnowledgeLoader] 总计加载 " + documents.size() + " 个文档段落");
        return documents;
    }

    /**
     * 加载单个文件并切分
     */
    public static List<Document> loadAndChunk(File file) {
        List<Document> chunks = new ArrayList<>();
        String fileName = file.getName().replace(".txt", "").replace(".md", "");

        try {
            String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            List<String> paragraphs = splitIntoParagraphs(content);

            int idx = 0;
            for (String para : paragraphs) {
                if (para.trim().length() < 20)
                    continue; // 跳过太短的段落

                String docId = fileName + "_" + (++idx);
                chunks.add(new Document(docId, para.trim(), fileName));
            }
        } catch (IOException e) {
            System.out.println("[KnowledgeLoader] 读取失败: " + file.getName() + " - " + e.getMessage());
        }

        return chunks;
    }

    /**
     * 按段落切分文本
     */
    private static List<String> splitIntoParagraphs(String content) {
        List<String> paragraphs = new ArrayList<>();

        // 先按"##"标题分割
        String[] sections = content.split("(?=## )");

        for (String section : sections) {
            if (section.trim().isEmpty())
                continue;

            // 如果段落太长，进一步切分
            if (section.length() > CHUNK_SIZE) {
                paragraphs.addAll(splitLongText(section));
            } else {
                paragraphs.add(section);
            }
        }

        return paragraphs;
    }

    /**
     * 切分过长的文本
     */
    private static List<String> splitLongText(String text) {
        List<String> chunks = new ArrayList<>();
        int start = 0;

        while (start < text.length()) {
            int end = Math.min(start + CHUNK_SIZE, text.length());

            // 尝试在句号处断开
            if (end < text.length()) {
                int lastPeriod = text.lastIndexOf("。", end);
                if (lastPeriod > start + CHUNK_SIZE / 2) {
                    end = lastPeriod + 1;
                }
            }

            chunks.add(text.substring(start, end));
            start = end - CHUNK_OVERLAP; // 重叠
            if (start < 0)
                start = 0;
        }

        return chunks;
    }

    // 测试
    public static void main(String[] args) {
        String knowledgePath = "src/shukangbao/ai/rag/knowledge";
        List<Document> docs = loadFromDirectory(knowledgePath);

        System.out.println("\n--- 示例文档 ---");
        for (int i = 0; i < Math.min(3, docs.size()); i++) {
            Document doc = docs.get(i);
            System.out.println("ID: " + doc.id);
            System.out.println("来源: " + doc.source);
            System.out.println("内容: " + doc.content.substring(0, Math.min(100, doc.content.length())) + "...");
            System.out.println();
        }
    }
}
