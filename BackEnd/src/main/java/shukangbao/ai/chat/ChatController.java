package shukangbao.ai.chat;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import shukangbao.ai.auth.ApiResponse;
import shukangbao.ai.auth.AuthConstants;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private static final Logger LOGGER = Logger.getLogger(ChatController.class.getName());
    private static final String CHAT_FILE_DIR = "chat-files";
    private static final String IMAGE_DIR = "picture";
    private static final String AUDIO_DIR = "audio";
    private static final Set<String> IMAGE_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp", ".bmp");
    private static final Set<String> AUDIO_EXTENSIONS = Set.of(".wav", ".pcm", ".amr", ".m4a");

    @Autowired
    private ChatService chatService;

    @Value("${storage.base-path:}")
    private String storagePath;

    @PostMapping("/text")
    public ResponseEntity<?> textChat(@RequestBody Map<String, String> body, HttpServletRequest request) {
        try {
            String sessionId = body.get("sessionId");
            String message = body.get("message");

            if (isEmpty(sessionId)) return badRequest("sessionId is required");
            if (isEmpty(message)) return badRequest("message is required");

            String reply = chatService.textChat(requireCurrentUserId(request), sessionId, message);
            return ok(Map.of("sessionId", sessionId, "reply", reply));
        } catch (Exception e) {
            return error("textChat", "text chat failed", e);
        }
    }

    @PostMapping("/photo")
    public ResponseEntity<?> photoChat(
            @RequestParam("sessionId") String sessionId,
            @RequestParam(value = "reportType", defaultValue = "report") String reportType,
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request) {

        try {
            if (isEmpty(sessionId)) return badRequest("sessionId is required");
            if (file == null || file.isEmpty()) return badRequest("image file is required");
            validateExtension(file.getOriginalFilename(), IMAGE_EXTENSIONS, "image");
            validateImageContent(file);

            Path dir = ensureDir(IMAGE_DIR);
            String fileName = buildFileName(file.getOriginalFilename());
            Path path = saveFile(file, dir, fileName);
            String imageUrl = "/chat-files/" + IMAGE_DIR + "/" + fileName;

            String reply = chatService.photoChat(
                    requireCurrentUserId(request),
                    sessionId,
                    path.toString(),
                    reportType,
                    imageUrl
            );

            return ok(Map.of(
                    "sessionId", sessionId,
                    "reply", reply,
                    "reportType", reportType,
                    "imageUrl", imageUrl
            ));
        } catch (Exception e) {
            return error("photoChat", "photo chat failed", e);
        }
    }

    @PostMapping("/voice")
    public ResponseEntity<?> voiceChat(@RequestBody Map<String, String> body, HttpServletRequest request) {
        try {
            String sessionId = body.get("sessionId");
            String transcript = body.get("transcript");

            if (isEmpty(sessionId)) return badRequest("sessionId is required");
            if (isEmpty(transcript)) return badRequest("transcript is required");

            String reply = chatService.voiceChat(requireCurrentUserId(request), sessionId, transcript);
            return ok(Map.of("sessionId", sessionId, "reply", reply));
        } catch (Exception e) {
            return error("voiceChat", "voice chat failed", e);
        }
    }

    @PostMapping("/voice/file")
    public ResponseEntity<?> voiceFileChat(
            @RequestParam("sessionId") String sessionId,
            @RequestParam(value = "duration", defaultValue = "0") int duration,
            @RequestParam("file") MultipartFile audioFile,
            HttpServletRequest request) {

        try {
            if (isEmpty(sessionId)) return badRequest("sessionId is required");
            if (audioFile == null || audioFile.isEmpty()) return badRequest("audio file is required");
            validateExtension(audioFile.getOriginalFilename(), AUDIO_EXTENSIONS, "audio");
            validateAudioContent(audioFile);

            Path dir = ensureDir(AUDIO_DIR);
            String fileName = buildFileName(audioFile.getOriginalFilename());
            Path path = saveFile(audioFile, dir, fileName);
            String audioUrl = "/chat-files/" + AUDIO_DIR + "/" + fileName;

            String transcript = chatService.recognizeSpeech(path.toFile());
            if (isEmpty(transcript)) {
                return okError("speech recognition failed");
            }

            String reply = chatService.voiceFileChat(
                    requireCurrentUserId(request),
                    sessionId,
                    transcript,
                    audioUrl,
                    duration
            );

            return ok(Map.of(
                    "sessionId", sessionId,
                    "transcript", transcript,
                    "reply", reply,
                    "duration", Math.max(duration, 0),
                    "audioUrl", audioUrl
            ));
        } catch (Exception e) {
            return error("voiceFileChat", "voice file processing failed", e);
        }
    }

    @GetMapping("/sessions")
    public ResponseEntity<?> getSessions(HttpServletRequest request) {
        try {
            return ok(Map.of("sessions", chatService.getSessions(requireCurrentUserId(request))));
        } catch (Exception e) {
            return error("getSessions", "load chat sessions failed", e);
        }
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<?> getMessages(@PathVariable("sessionId") String sessionId, HttpServletRequest request) {
        try {
            if (isEmpty(sessionId)) return badRequest("sessionId is required");
            return ok(Map.of("messages", chatService.getMessages(requireCurrentUserId(request), sessionId)));
        } catch (Exception e) {
            return error("getMessages", "load chat messages failed", e);
        }
    }

    private Path ensureDir(String subDir) throws Exception {
        String base = isEmpty(storagePath)
                ? Paths.get(System.getProperty("user.dir"), "data", CHAT_FILE_DIR).toString()
                : Paths.get(storagePath, CHAT_FILE_DIR).toString();

        Path path = Paths.get(base, subDir);
        if (!Files.exists(path)) {
            Files.createDirectories(path);
            LOGGER.info("Created directory: " + path);
        }
        return path;
    }

    private Path saveFile(MultipartFile file, Path dir, String fileName) throws Exception {
        Path target = dir.resolve(fileName);
        file.transferTo(target.toFile());
        LOGGER.info("Saved file: " + target.toAbsolutePath());
        return target;
    }

    private String buildFileName(String original) {
        String safeName = original == null ? "file" : Paths.get(original).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        return UUID.randomUUID() + "_" + safeName;
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    private long requireCurrentUserId(HttpServletRequest request) {
        Object value = request.getAttribute(AuthConstants.CURRENT_USER_ID_ATTR);
        if (value instanceof Long longValue) {
            return longValue;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        throw new IllegalStateException("current user id is missing");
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
        LOGGER.severe("[ChatController] " + tag + " error: " + e.getMessage());
        return ResponseEntity.internalServerError()
                .body(ApiResponse.error(500, msg));
    }

    private void validateExtension(String originalFilename, Set<String> allowedExtensions, String fileTypeName) {
        String extension = getExtension(originalFilename);
        if (!allowedExtensions.contains(extension)) {
            throw new IllegalArgumentException(fileTypeName + " file type is not supported: " + extension);
        }
    }

    private void validateImageContent(MultipartFile file) throws Exception {
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(file.getBytes())) {
            if (ImageIO.read(inputStream) == null) {
                throw new IllegalArgumentException("image file content is invalid");
            }
        }
    }

    private void validateAudioContent(MultipartFile file) throws Exception {
        byte[] bytes = file.getBytes();
        if (bytes.length < 12) {
            throw new IllegalArgumentException("audio file content is invalid");
        }

        String extension = getExtension(file.getOriginalFilename());
        boolean valid = switch (extension) {
            case ".wav" -> isWav(bytes);
            case ".amr" -> isAmr(bytes);
            case ".m4a" -> isM4a(bytes);
            case ".pcm" -> isLikelyPcm(file, bytes);
            default -> false;
        };

        if (!valid) {
            throw new IllegalArgumentException("audio file content is invalid");
        }
    }

    private boolean isWav(byte[] bytes) {
        return containsAt(bytes, 0, "RIFF") && containsAt(bytes, 8, "WAVE");
    }

    private boolean isAmr(byte[] bytes) {
        return containsAt(bytes, 0, "#!AMR");
    }

    private boolean isM4a(byte[] bytes) {
        return containsAt(bytes, 4, "ftyp");
    }

    private boolean isLikelyPcm(MultipartFile file, byte[] bytes) {
        String contentType = file.getContentType();
        if (contentType != null) {
            String normalized = contentType.toLowerCase(Locale.ROOT);
            if (normalized.contains("audio/pcm") || normalized.contains("audio/l16") || normalized.contains("application/octet-stream")) {
                return true;
            }
        }
        return bytes.length > 128;
    }

    private boolean containsAt(byte[] bytes, int offset, String text) {
        if (bytes.length < offset + text.length()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            if ((byte) text.charAt(i) != bytes[offset + i]) {
                return false;
            }
        }
        return true;
    }

    private String getExtension(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return "";
        }
        return originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase(Locale.ROOT);
    }
}
