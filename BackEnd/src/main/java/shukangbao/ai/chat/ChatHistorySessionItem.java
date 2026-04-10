package shukangbao.ai.chat;

public record ChatHistorySessionItem(
        String sessionId,
        String title,
        String lastMessage,
        long createdAt,
        long updatedAt
) {
}
