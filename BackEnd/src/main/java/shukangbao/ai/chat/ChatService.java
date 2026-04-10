package shukangbao.ai.chat;

import org.json.JSONObject;
import org.springframework.stereotype.Service;
import shukangbao.ai.common.ReportType;
import shukangbao.ai.common.Utils;
import shukangbao.ai.ocr.ConfigManager;
import shukangbao.ai.ocr.LocalImageOCRProcessor;
import shukangbao.ai.ocr.ReportProcessor;
import shukangbao.ai.rag.VectorRAG;

import java.io.File;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

@Service
public class ChatService {

    private static final Logger LOGGER = Logger.getLogger(ChatService.class.getName());
    private static final int HISTORY_RESTORE_LIMIT = 20;
    private static final String PHOTO_ANALYSIS_PROMPT = "请帮我分析这份报告";

    private final ChatPersistenceStore chatPersistenceStore;

    public ChatService(ChatPersistenceStore chatPersistenceStore) {
        this.chatPersistenceStore = chatPersistenceStore;
    }

    public String textChat(long userId, String sessionId, String message) {
        LOGGER.info("[Chat] text chat, session=" + sessionId);

        KimiChatClient client = ChatSession.getOrCreate(buildMemorySessionKey(userId, sessionId));
        hydrateClientIfNeeded(userId, sessionId, client);

        if (ChatSession.hasRAG()) {
            try {
                VectorRAG rag = ChatSession.getRAGProvider();
                JSONObject ragResult = rag.ask(message);
                String ragContent = ragResult.optString("data", "");
                if (!ragContent.isEmpty()) {
                    String ragContext = "以下是知识库召回的相关内容，请结合它回答用户问题：\n" + ragContent;
                    client.injectContext("system", ragContext);
                    LOGGER.info("[Chat] injected RAG context");
                }
            } catch (Exception e) {
                LOGGER.warning("[Chat] RAG failed: " + e.getMessage());
            }
        }

        String reply = client.sendChat(message);
        long now = Instant.now().toEpochMilli();
        persistTextExchange(userId, sessionId, message, reply, now);
        return reply;
    }

    public String photoChat(long userId, String sessionId, String imagePath, String reportType, String imageUrl) {
        LOGGER.info("[Chat] photo chat, session=" + sessionId);

        String ocrText;
        try {
            LocalImageOCRProcessor ocrProcessor = new LocalImageOCRProcessor();
            ocrText = ocrProcessor.processLocalFile(imagePath);
            if (ocrText == null || ocrText.trim().isEmpty()) {
                return "[异常] OCR 结果为空";
            }
        } catch (Exception e) {
            return "[异常] OCR 失败: " + e.getMessage();
        }

        String structuredJson;
        try {
            String templateContent = ConfigManager.TEMPLATES.getOrDefault(
                    reportType,
                    ConfigManager.TEMPLATES.get(ReportType.DEFAULT_REPORT_TYPE)
            );

            ReportProcessor processor = new ReportProcessor(
                    ConfigManager.KIMI_MODEL,
                    ConfigManager.KIMI_API_URL,
                    ConfigManager.KIMI_API_KEY,
                    Utils.HTTP_CLIENT,
                    LOGGER,
                    new JSONObject(templateContent)
            );

            JSONObject input = new JSONObject().put("markdown", ocrText);
            structuredJson = processor.process(input, "chat_photo_upload");
        } catch (Exception e) {
            return "[异常] 报告解析失败: " + e.getMessage();
        }

        KimiChatClient client = ChatSession.getOrCreate(buildMemorySessionKey(userId, sessionId));
        hydrateClientIfNeeded(userId, sessionId, client);
        client.injectContext("user", "这是一份结构化后的医疗报告，请基于它回答：\n" + structuredJson);
        String reply = client.sendChat(PHOTO_ANALYSIS_PROMPT);

        long now = Instant.now().toEpochMilli();
        chatPersistenceStore.saveMessage(userId, sessionId, new ChatHistoryMessageItem(
                UUID.randomUUID().toString(),
                "[" + reportType + "]",
                true,
                imageUrl,
                true,
                false,
                0,
                null,
                now
        ));
        chatPersistenceStore.saveMessage(userId, sessionId, new ChatHistoryMessageItem(
                UUID.randomUUID().toString(),
                reply,
                false,
                null,
                false,
                false,
                0,
                null,
                now + 1
        ));
        return reply;
    }

    public String voiceChat(long userId, String sessionId, String transcript) {
        LOGGER.info("[Chat] voice chat, session=" + sessionId);
        return textChat(userId, sessionId, transcript);
    }

    public String recognizeSpeech(File audioFile) {
        LOGGER.info("[Chat] ASR: " + audioFile.getName());
        if (audioFile.length() > 5 * 1024 * 1024) {
            LOGGER.warning("audio file is too large");
            return "";
        }

        String result = AsrService.recognize(audioFile);
        if (result == null || result.trim().isEmpty()) {
            LOGGER.warning("ASR result is empty");
            return "";
        }
        return result;
    }

    public List<ChatHistorySessionItem> getSessions(long userId) {
        return chatPersistenceStore.getSessions(userId);
    }

    public List<ChatHistoryMessageItem> getMessages(long userId, String sessionId) {
        return chatPersistenceStore.getMessages(userId, sessionId);
    }

    private void hydrateClientIfNeeded(long userId, String sessionId, KimiChatClient client) {
        if (client.getHistorySize() > 1) {
            return;
        }

        for (ChatHistoryMessageItem item : chatPersistenceStore.getRecentMessages(userId, sessionId, HISTORY_RESTORE_LIMIT)) {
            String content = item.text();
            if ((content == null || content.isBlank()) && item.isImage()) {
                content = "[图片]";
            }
            if (content == null || content.isBlank()) {
                continue;
            }
            client.injectContext(item.isUser() ? "user" : "assistant", content);
        }
    }

    private void persistTextExchange(long userId, String sessionId, String message, String reply, long now) {
        chatPersistenceStore.saveMessage(userId, sessionId, new ChatHistoryMessageItem(
                UUID.randomUUID().toString(),
                message,
                true,
                null,
                false,
                false,
                0,
                null,
                now
        ));
        chatPersistenceStore.saveMessage(userId, sessionId, new ChatHistoryMessageItem(
                UUID.randomUUID().toString(),
                reply,
                false,
                null,
                false,
                false,
                0,
                null,
                now + 1
        ));
    }

    private String buildMemorySessionKey(long userId, String sessionId) {
        return userId + ":" + sessionId;
    }
}
