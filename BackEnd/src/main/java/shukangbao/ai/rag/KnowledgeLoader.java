package shukangbao.ai.rag;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * 知识库加载器。
 */
public class KnowledgeLoader {

    private static final Logger LOGGER = Logger.getLogger(KnowledgeLoader.class.getName());
    private static final int CHUNK_SIZE = 300;
    private static final int CHUNK_OVERLAP = 50;

    public static List<Document> loadFromDirectory(String dirPath) {
        List<Document> documents = new ArrayList<>();
        File dir = new File(dirPath);

        if (!dir.exists() || !dir.isDirectory()) {
            LOGGER.warning("[KnowledgeLoader] 目录不存在: " + dirPath);
            return documents;
        }

        File[] files = dir.listFiles((d, name) -> name.endsWith(".txt") || name.endsWith(".md"));
        if (files == null) {
            return documents;
        }

        for (File file : files) {
            List<Document> chunks = loadAndChunk(file);
            documents.addAll(chunks);
            LOGGER.info("[KnowledgeLoader] 加载 " + file.getName() + " -> " + chunks.size() + " 段");
        }

        LOGGER.info("[KnowledgeLoader] 总计加载 " + documents.size() + " 个文档段落");
        return documents;
    }

    public static List<Document> loadAndChunk(File file) {
        List<Document> chunks = new ArrayList<>();
        String fileName = file.getName().replace(".txt", "").replace(".md", "");

        try {
            String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            List<String> paragraphs = splitIntoParagraphs(content);

            int idx = 0;
            for (String para : paragraphs) {
                if (para.trim().length() < 20) {
                    continue;
                }

                String docId = fileName + "_" + (++idx);
                chunks.add(new Document(docId, para.trim(), fileName));
            }
        } catch (IOException e) {
            LOGGER.warning("[KnowledgeLoader] 读取失败: " + file.getName() + " - " + e.getMessage());
        }

        return chunks;
    }

    private static List<String> splitIntoParagraphs(String content) {
        List<String> paragraphs = new ArrayList<>();
        String[] sections = content.split("(?=## )");

        for (String section : sections) {
            if (section.trim().isEmpty()) {
                continue;
            }
            if (section.length() > CHUNK_SIZE) {
                paragraphs.addAll(splitLongText(section));
            } else {
                paragraphs.add(section);
            }
        }

        return paragraphs;
    }

    private static List<String> splitLongText(String text) {
        List<String> chunks = new ArrayList<>();
        int start = 0;

        while (start < text.length()) {
            int previousStart = start;
            int end = Math.min(start + CHUNK_SIZE, text.length());
            if (end < text.length()) {
                int lastPeriod = text.lastIndexOf("。", end);
                if (lastPeriod > start + CHUNK_SIZE / 2) {
                    end = lastPeriod + 1;
                }
            }

            chunks.add(text.substring(start, end));
            if (end >= text.length()) {
                break;
            }

            start = Math.max(previousStart + 1, end - CHUNK_OVERLAP);
        }

        return chunks;
    }

    public static void main(String[] args) {
        String knowledgePath = "src/main/java/shukangbao/ai/rag/knowledge";
        List<Document> docs = loadFromDirectory(knowledgePath);

        LOGGER.info("--- 示例文档 ---");
        for (int i = 0; i < Math.min(3, docs.size()); i++) {
            Document doc = docs.get(i);
            LOGGER.info("ID: " + doc.id);
            LOGGER.info("来源: " + doc.source);
            LOGGER.info("内容: " + doc.content.substring(0, Math.min(100, doc.content.length())) + "...");
        }
    }
}
