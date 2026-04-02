package shukangbao.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${storage.base-path:}")
    private String storagePath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 确定实际存储路径
        String actualStoragePath;
        if (storagePath == null || storagePath.trim().isEmpty()) {
            // 如果没有配置，使用项目根目录下的 data/storage
            String userDir = System.getProperty("user.dir");
            actualStoragePath = "file:" + userDir + "/data/storage/";
        } else {
            // 使用配置的路径
            actualStoragePath = "file:" + storagePath + "/";
        }

        // 确保路径以斜杠结尾
        if (!actualStoragePath.endsWith("/")) {
            actualStoragePath += "/";
        }

        // 将 URL 路径 /storage/** 映射到本地磁盘路径
        registry.addResourceHandler("/storage/**")
                .addResourceLocations(actualStoragePath)
                .setCachePeriod(3600); // 缓存1小时
    }
}