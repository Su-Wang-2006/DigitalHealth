package shukangbao.ai.chat;

import org.json.JSONObject;
import org.springframework.stereotype.Service;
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
    private static final String PHOTO_ANALYSIS_PROMPT = "请基于这张图片的OCR识别结果回答用户问题";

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

        String ocrText = OcrService.recognize(new File(imagePath));
        if (ocrText == null || ocrText.trim().isEmpty()) {
            return "[异常] OCR 结果为空";
        }

        KimiChatClient client = ChatSession.getOrCreate(buildMemorySessionKey(userId, sessionId));
        hydrateClientIfNeeded(userId, sessionId, client);
        client.injectContext(
                "user",
                "这是图片经过 OCR 后得到的文本，请基于这些识别内容回答，不要假设图片里没有出现的信息：\n" + ocrText
        );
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

    public String voiceFileChat(long userId, String sessionId, String transcript, String audioUrl, int duration) {
        LOGGER.info("[Chat] voice file chat, session=" + sessionId);

        KimiChatClient client = ChatSession.getOrCreate(buildMemorySessionKey(userId, sessionId));
        hydrateClientIfNeeded(userId, sessionId, client);

        if (ChatSession.hasRAG()) {
            try {
                VectorRAG rag = ChatSession.getRAGProvider();
                JSONObject ragResult = rag.ask(transcript);
                String ragContent = ragResult.optString("data", "");
                if (!ragContent.isEmpty()) {
                    String ragContext = "æµ ãƒ¤ç¬…é„îˆœç…¡ç’‡å——ç°±é™î„€æ´–é¨å‹­æµ‰éå†²å”´ç€¹ç™¸ç´ç’‡é£Žç²¨éšå ç• é¥ç‚µç“Ÿé¢ã„¦åŸ›é—‚î‡€î•½é”›æ­•n" + ragContent;
                    client.injectContext("system", ragContext);
                    LOGGER.info("[Chat] injected RAG context");
                }
            } catch (Exception e) {
                LOGGER.warning("[Chat] RAG failed: " + e.getMessage());
            }
        }

        String reply = client.sendChat(transcript);
        long now = Instant.now().toEpochMilli();
        chatPersistenceStore.saveMessage(userId, sessionId, new ChatHistoryMessageItem(
                UUID.randomUUID().toString(),
                transcript,
                true,
                null,
                false,
                true,
                Math.max(duration, 0),
                audioUrl,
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
