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
import java.util.logging.Logger;

@Service
public class ChatService {

    private static final Logger LOGGER = Logger.getLogger(ChatService.class.getName());

    public String textChat(String sessionId, String message) {
        LOGGER.info("[Chat] 文本问答, session=" + sessionId);

        KimiChatClient client = ChatSession.getOrCreate(sessionId);

        if (ChatSession.hasRAG()) {
            try {
                VectorRAG rag = ChatSession.getRAGProvider();
                JSONObject ragResult = rag.ask(message);
                String ragContent = ragResult.optString("data", "");
                if (!ragContent.isEmpty()) {
                    String ragContext = "【参考资料】以下是从知识库检索到的相关信息，请结合这些信息回答用户问题：\n" + ragContent;
                    client.injectContext("system", ragContext);
                    LOGGER.info("[Chat] RAG 检索结果已注入上下文");
                }
            } catch (Exception e) {
                LOGGER.warning("[Chat] RAG 检索失败: " + e.getMessage());
            }
        }

        return client.sendChat(message);
    }

    public String photoChat(String sessionId, String imagePath, String reportType) {
        LOGGER.info("[Chat] 图片问答, session=" + sessionId);

        String ocrText;
        try {
            LocalImageOCRProcessor ocrProcessor = new LocalImageOCRProcessor();
            ocrText = ocrProcessor.processLocalFile(imagePath);
            if (ocrText == null || ocrText.trim().isEmpty()) {
                return "[错误] OCR 识别失败";
            }
        } catch (Exception e) {
            return "[错误] OCR 失败: " + e.getMessage();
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
            return "[错误] 报告解析失败: " + e.getMessage();
        }

        KimiChatClient client = ChatSession.getOrCreate(sessionId);
        client.injectContext("user", "用户上传报告如下：\n" + structuredJson + "\n请结合结构化内容作答。");
        return client.sendChat("请帮我分析这份报告");
    }

    public String voiceChat(String sessionId, String transcript) {
        LOGGER.info("[Chat] 语音问答, session=" + sessionId);
        return textChat(sessionId, transcript);
    }

    public String recognizeSpeech(File audioFile) {
        LOGGER.info("[Chat] 调用 ASR: " + audioFile.getName());
        if (audioFile.length() > 5 * 1024 * 1024) {
            LOGGER.warning("音频文件过大");
            return "";
        }

        String result = AsrService.recognize(audioFile);
        if (result == null || result.trim().isEmpty()) {
            LOGGER.warning("ASR 识别失败");
            return "";
        }
        return result;
    }
}
