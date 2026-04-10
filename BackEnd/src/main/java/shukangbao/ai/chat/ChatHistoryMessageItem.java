package shukangbao.ai.chat;

public record ChatHistoryMessageItem(
        String id,
        String text,
        boolean isUser,
        String imageUrl,
        boolean isImage,
        boolean isVoice,
        int voiceDuration,
        String voiceFilePath,
        long createdAt
) {
}
