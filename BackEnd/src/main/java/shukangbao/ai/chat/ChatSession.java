package shukangbao.ai.chat;

import shukangbao.ai.rag.VectorRAG;

import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class ChatSession {

    private static final Logger LOGGER = Logger.getLogger(ChatSession.class.getName());
    private static final Duration MAX_IDLE_DURATION = Duration.ofMinutes(30);
    private static final int MAX_SESSION_COUNT = 200;

    private static final ConcurrentHashMap<String, SessionHolder> SESSION_MAP = new ConcurrentHashMap<>();
    private static VectorRAG ragProvider = null;

    public static KimiChatClient getOrCreate(String sessionId) {
        cleanupExpiredSessions();
        SessionHolder holder = SESSION_MAP.compute(sessionId, (id, existing) -> {
            if (existing == null) {
                LOGGER.info("[ChatSession] 创建新会话: " + id);
                return new SessionHolder(new KimiChatClient());
            }
            existing.touch();
            return existing;
        });
        trimOversizedPool();
        return holder.client;
    }

    public static void destroy(String sessionId) {
        SessionHolder removed = SESSION_MAP.remove(sessionId);
        if (removed != null) {
            LOGGER.info("[ChatSession] 销毁会话: " + sessionId);
        }
    }

    public static int activeCount() {
        cleanupExpiredSessions();
        return SESSION_MAP.size();
    }

    public static void clearAll() {
        SESSION_MAP.clear();
        LOGGER.info("[ChatSession] 已清空所有会话");
    }

    public static void setRAGProvider(VectorRAG rag) {
        ragProvider = rag;
        LOGGER.info("[ChatSession] RAG provider 已设置");
    }

    public static VectorRAG getRAGProvider() {
        return ragProvider;
    }

    public static boolean hasRAG() {
        return ragProvider != null;
    }

    private static void cleanupExpiredSessions() {
        Instant now = Instant.now();
        Iterator<Map.Entry<String, SessionHolder>> iterator = SESSION_MAP.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, SessionHolder> entry = iterator.next();
            if (Duration.between(entry.getValue().lastAccessAt, now).compareTo(MAX_IDLE_DURATION) > 0) {
                iterator.remove();
                LOGGER.info("[ChatSession] 清理超时会话: " + entry.getKey());
            }
        }
    }

    private static void trimOversizedPool() {
        if (SESSION_MAP.size() <= MAX_SESSION_COUNT) {
            return;
        }

        String oldestSessionId = null;
        Instant oldestTime = null;
        for (Map.Entry<String, SessionHolder> entry : SESSION_MAP.entrySet()) {
            if (oldestTime == null || entry.getValue().lastAccessAt.isBefore(oldestTime)) {
                oldestTime = entry.getValue().lastAccessAt;
                oldestSessionId = entry.getKey();
            }
        }

        if (oldestSessionId != null) {
            SESSION_MAP.remove(oldestSessionId);
            LOGGER.info("[ChatSession] 会话池已满，移除最久未使用会话: " + oldestSessionId);
        }
    }

    private static class SessionHolder {
        private final KimiChatClient client;
        private Instant lastAccessAt;

        private SessionHolder(KimiChatClient client) {
            this.client = client;
            this.lastAccessAt = Instant.now();
        }

        private void touch() {
            this.lastAccessAt = Instant.now();
        }
    }
}
