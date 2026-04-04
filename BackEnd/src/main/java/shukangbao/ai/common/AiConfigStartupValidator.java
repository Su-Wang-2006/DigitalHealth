package shukangbao.ai.common;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import shukangbao.ai.airep.DeepSeekClient;
import shukangbao.ai.aiprof.AIProcessor;
import shukangbao.ai.chat.AsrService;
import shukangbao.ai.chat.ChatConfig;
import shukangbao.ai.ocr.ConfigManager;

import java.util.ArrayList;
import java.util.List;

@Component
public class AiConfigStartupValidator {

    @Value("${app.fail-fast.ai-config:true}")
    private boolean failFastAiConfig;

    @PostConstruct
    public void validate() {
        List<String> errors = new ArrayList<>();

        addIfInvalid(errors, "聊天语音识别", AsrService.isReady(), AsrService.getInitError());
        addIfInvalid(errors, "聊天 Kimi", ChatConfig.isReady(), ChatConfig.getInitError());
        addIfInvalid(errors, "报告解读 DeepSeek", DeepSeekClient.isReady(), DeepSeekClient.getInitError());
        addIfInvalid(errors, "OCR", ConfigManager.isReady(), ConfigManager.getInitError());
        addIfInvalid(errors, "健康画像 AI", AIProcessor.isReady(), AIProcessor.getInitError());

        if (!errors.isEmpty() && failFastAiConfig) {
            throw new IllegalStateException("AI 配置校验失败: " + String.join(" | ", errors));
        }
    }

    private void addIfInvalid(List<String> errors, String module, boolean ready, String error) {
        if (!ready) {
            errors.add(module + ": " + (error == null ? "配置未就绪" : error));
        }
    }
}
