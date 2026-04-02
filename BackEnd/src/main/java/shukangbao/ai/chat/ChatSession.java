package shukangbao.ai.chat;

import shukangbao.ai.rag.VectorRAG;

import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * 内存级会话管理器
 *
 * 按 sessionId 管理 KimiChatClient 实例，支持多轮对话。
 * 预留 RAG provider 接口，后期接入 VectorRAG。
 */
public class ChatSession {

    private static final Logger LOGGER = Logger.getLogger(ChatSession.class.getName());

    /**
     * 会话池：sessionId → KimiChatClient
     */
    private static final ConcurrentHashMap<String, KimiChatClient> SESSION_MAP = new ConcurrentHashMap<>();

    /**
     * RAG provider（预留，默认 null）
     */
    private static VectorRAG ragProvider = null;

    /**
     * 获取或创建会话
     */
    public static KimiChatClient getOrCreate(String sessionId) {
        return SESSION_MAP.computeIfAbsent(sessionId, id -> {
            LOGGER.info("[ChatSession] 创建新会话: " + id);
            return new KimiChatClient();
        });
    }

    /**
     * 销毁指定会话
     */
    public static void destroy(String sessionId) {
        KimiChatClient removed = SESSION_MAP.remove(sessionId);
        if (removed != null) {
            LOGGER.info("[ChatSession] 销毁会话: " + sessionId);
        }
    }

    /**
     * 获取当前活跃会话数
     */
    public static int activeCount() {
        return SESSION_MAP.size();
    }

    /**
     * 清空所有会话
     */
    public static void clearAll() {
        SESSION_MAP.clear();
        LOGGER.info("[ChatSession] 已清空所有会话");
    }

    /**
     * 设置 RAG provider（后期接入 VectorRAG）
     */
    public static void setRAGProvider(VectorRAG rag) {
        ragProvider = rag;
        LOGGER.info("[ChatSession] RAG provider 已设置");
    }

    /**
     * 获取 RAG provider
     */
    public static VectorRAG getRAGProvider() {
        return ragProvider;
    }

    /**
     * 是否已配置 RAG
     */
    public static boolean hasRAG() {
        return ragProvider != null;
    }
}