package shukangbao.ai.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 文件存储服务
 * 
 * 存储结构: storage/{accountId}/{memberId}/{date}/{filename}
 */
@Service
public class FileStorageService {

    @Value("${storage.base-path:data/storage}")
    private String basePath;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    /**
     * 存储上传的文件
     *
     * @param file      上传的文件
     * @param accountId 账号ID
     * @param memberId  成员ID
     * @param date      报告日期
     * @return 文件的相对存储路径
     */
    public String store(MultipartFile file, Long accountId, Long memberId, LocalDate date) throws IOException {
        // 构建目标目录路径
        String dateStr = date.format(DATE_FORMAT);
        Path targetDir = Paths.get(basePath, accountId.toString(), memberId.toString(), dateStr);

        // 创建目录（如果不存在）
        Files.createDirectories(targetDir);

        // 生成唯一文件名（避免冲突）
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        String uniqueFilename = UUID.randomUUID().toString() + extension;

        // 保存文件
        Path targetPath = targetDir.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        // 返回相对路径
        return Paths.get(accountId.toString(), memberId.toString(), dateStr, uniqueFilename).toString();
    }

    /**
     * 获取文件的绝对路径
     *
     * @param relativePath 相对路径
     * @return 绝对路径
     */
    public Path getAbsolutePath(String relativePath) {
        return Paths.get(basePath).resolve(relativePath);
    }

    /**
     * 删除文件
     *
     * @param relativePath 相对路径
     * @return 是否删除成功
     */
    public boolean delete(String relativePath) {
        try {
            Path path = getAbsolutePath(relativePath);
            return Files.deleteIfExists(path);
        } catch (IOException e) {
            return false;
        }
    }
}
