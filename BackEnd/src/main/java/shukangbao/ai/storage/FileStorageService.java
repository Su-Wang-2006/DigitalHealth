package shukangbao.ai.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final Set<String> ALLOWED_ARCHIVE_EXTENSIONS = Set.of(
            ".jpg", ".jpeg", ".png", ".webp", ".bmp", ".pdf"
    );
    private static final Set<String> ALLOWED_AVATAR_EXTENSIONS = Set.of(
            ".jpg", ".jpeg", ".png", ".webp"
    );

    @Value("${storage.base-path:data/storage}")
    private String basePath;

    public String store(MultipartFile file, Long accountId, Long memberId, LocalDate date) throws IOException {
        String dateStr = date.format(DATE_FORMAT);
        Path targetDir = Paths.get(basePath, accountId.toString(), memberId.toString(), dateStr);
        Files.createDirectories(targetDir);

        String extension = resolveExtension(file);
        validateArchiveExtension(extension);
        validateArchiveContent(file, extension);
        String uniqueFilename = UUID.randomUUID() + extension;

        Path targetPath = targetDir.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        return Paths.get(accountId.toString(), memberId.toString(), dateStr, uniqueFilename).toString();
    }

    public String storeAvatar(MultipartFile file, Long accountId, Long memberId) throws IOException {
        Path targetDir = Paths.get(basePath, accountId.toString(), memberId.toString(), "avatar");
        Files.createDirectories(targetDir);

        String extension = resolveExtension(file);
        validateAvatarExtension(extension);
        validateImageContent(file);
        String uniqueFilename = "avatar-" + UUID.randomUUID() + extension;

        Path targetPath = targetDir.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        return Paths.get(accountId.toString(), memberId.toString(), "avatar", uniqueFilename).toString();
    }

    public Path getAbsolutePath(String relativePath) {
        return Paths.get(basePath).resolve(relativePath);
    }

    public boolean delete(String relativePath) {
        try {
            return Files.deleteIfExists(getAbsolutePath(relativePath));
        } catch (IOException e) {
            return false;
        }
    }

    private void validateArchiveExtension(String extension) {
        if (!ALLOWED_ARCHIVE_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Unsupported file type: " + extension);
        }
    }

    private void validateAvatarExtension(String extension) {
        if (!ALLOWED_AVATAR_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Unsupported avatar file type: " + extension);
        }
    }

    private void validateArchiveContent(MultipartFile file, String extension) throws IOException {
        if (".pdf".equals(extension)) {
            validatePdfContent(file);
            return;
        }
        validateImageContent(file);
    }

    private void validateImageContent(MultipartFile file) throws IOException {
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(file.getBytes())) {
            if (ImageIO.read(inputStream) == null) {
                throw new IllegalArgumentException("Invalid image file content");
            }
        }
    }

    private void validatePdfContent(MultipartFile file) throws IOException {
        byte[] bytes = file.getBytes();
        if (bytes.length < 5 || !startsWith(bytes, "%PDF-")) {
            throw new IllegalArgumentException("Invalid PDF file content");
        }
    }

    private boolean startsWith(byte[] bytes, String text) {
        if (bytes.length < text.length()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            if ((byte) text.charAt(i) != bytes[i]) {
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

    private String resolveExtension(MultipartFile file) {
        String extension = getExtension(file.getOriginalFilename());
        if (!extension.isBlank()) {
            return extension;
        }

        String contentType = file.getContentType();
        if (contentType == null) {
            return "";
        }

        return switch (contentType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg", "image/jpg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/bmp" -> ".bmp";
            case "application/pdf" -> ".pdf";
            default -> "";
        };
    }
}
