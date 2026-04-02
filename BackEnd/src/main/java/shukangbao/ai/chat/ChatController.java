package shukangbao.ai.chat;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import shukangbao.ai.auth.ApiResponse;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private static final Logger LOGGER = Logger.getLogger(ChatController.class.getName());

    private static final String IMAGE_DIR = "picture";
    private static final String AUDIO_DIR = "audio";

    @Autowired
    private ChatService chatService;

    @Value("${storage.base-path:}")
    private String storagePath;

    /* ======================= 文本问答 ======================= */
    @PostMapping("/text")
    public ResponseEntity<?> textChat(@RequestBody Map<String, String> body) {
        try {
            String sessionId = body.get("sessionId");
            String message = body.get("message");

            if (isEmpty(sessionId)) return badRequest("sessionId 不能为空");
            if (isEmpty(message)) return badRequest("message 不能为空");

            String reply = chatService.textChat(sessionId, message);

            return ok(Map.of(
                    "sessionId", sessionId,
                    "reply", reply
            ));

        } catch (Exception e) {
            return error("textChat", "问答失败", e);
        }
    }

    /* ======================= 图片问答 ======================= */
    @PostMapping("/photo")
    public ResponseEntity<?> photoChat(
            @RequestParam("sessionId") String sessionId,
            @RequestParam(value = "reportType", defaultValue = "检验报告") String reportType,
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request) {

        try {
            if (isEmpty(sessionId)) return badRequest("sessionId 不能为空");
            if (file == null || file.isEmpty()) return badRequest("请上传图片文件");

            Path dir = ensureDir(IMAGE_DIR);
            String fileName = buildFileName(file.getOriginalFilename());
            Path path = saveFile(file, dir, fileName);

            String reply = chatService.photoChat(sessionId, path.toString(), reportType);
            String imageUrl = buildFullUrl(request, "/storage/" + IMAGE_DIR + "/" + fileName);

            return ok(Map.of(
                    "sessionId", sessionId,
                    "reply", reply,
                    "reportType", reportType,
                    "imageUrl", imageUrl
            ));

        } catch (Exception e) {
            return error("photoChat", "拍照问答失败", e);
        }
    }

    /* ======================= 语音（文本） ======================= */
    @PostMapping("/voice")
    public ResponseEntity<?> voiceChat(@RequestBody Map<String, String> body) {
        try {
            String sessionId = body.get("sessionId");
            String transcript = body.get("transcript");

            if (isEmpty(sessionId)) return badRequest("sessionId 不能为空");
            if (isEmpty(transcript)) return badRequest("transcript 不能为空");

            String reply = chatService.voiceChat(sessionId, transcript);

            return ok(Map.of(
                    "sessionId", sessionId,
                    "reply", reply
            ));

        } catch (Exception e) {
            return error("voiceChat", "语音问答失败", e);
        }
    }

    /* ======================= 语音文件 ======================= */
    @PostMapping("/voice/file")
    public ResponseEntity<?> voiceFileChat(
            @RequestParam("sessionId") String sessionId,
            @RequestParam("file") MultipartFile audioFile,
            HttpServletRequest request) {

        try {
            if (isEmpty(sessionId)) return badRequest("sessionId 不能为空");
            if (audioFile == null || audioFile.isEmpty()) return badRequest("请上传语音文件");

            Path dir = ensureDir(AUDIO_DIR);
            String fileName = buildFileName(audioFile.getOriginalFilename());
            Path path = saveFile(audioFile, dir, fileName);

            String transcript = chatService.recognizeSpeech(path.toFile());

            if (isEmpty(transcript)) {
                return okError("语音识别失败，请清晰地说出内容");
            }

            String reply = chatService.textChat(sessionId, transcript);
            String audioUrl = buildFullUrl(request, "/storage/" + AUDIO_DIR + "/" + fileName);

            return ok(Map.of(
                    "sessionId", sessionId,
                    "transcript", transcript,
                    "reply", reply,
                    "duration", 0,
                    "audioUrl", audioUrl
            ));

        } catch (Exception e) {
            return error("voiceFileChat", "语音处理失败", e);
        }
    }

    /* ======================= 工具方法 ======================= */

    private Path ensureDir(String subDir) throws Exception {
        String base = (isEmpty(storagePath))
                ? System.getProperty("user.dir") + "/data/storage"
                : storagePath;

        Path path = Paths.get(base, subDir);
        if (!Files.exists(path)) {
            Files.createDirectories(path);
            LOGGER.info("创建目录: " + path);
        }
        return path;
    }

    private Path saveFile(MultipartFile file, Path dir, String fileName) throws Exception {
        Path target = dir.resolve(fileName);
        file.transferTo(target.toFile());
        LOGGER.info("文件已保存: " + target.toAbsolutePath());
        return target;
    }

    private String buildFileName(String original) {
        return UUID.randomUUID() + "_" + (original == null ? "file" : original);
    }

    private String buildFullUrl(HttpServletRequest request, String relativePath) {
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();

        if ((scheme.equals("http") && port == 80) || (scheme.equals("https") && port == 443)) {
            return scheme + "://" + host + relativePath;
        }
        return scheme + "://" + host + ":" + port + relativePath;
    }

    private boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    private ResponseEntity<?> ok(Map<String, Object> data) {
        return ResponseEntity.ok(ApiResponse.success("OK", data));
    }

    private ResponseEntity<?> badRequest(String msg) {
        return ResponseEntity.badRequest().body(ApiResponse.error(400, msg));
    }

    private ResponseEntity<?> okError(String msg) {
        return ResponseEntity.ok(ApiResponse.error(400, msg));
    }

    private ResponseEntity<?> error(String tag, String msg, Exception e) {
        LOGGER.severe("[ChatController] " + tag + " 异常: " + e.getMessage());
        return ResponseEntity.internalServerError()
                .body(ApiResponse.error(500, msg + ": " + e.getMessage()));
    }
}
