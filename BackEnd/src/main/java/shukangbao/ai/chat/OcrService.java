package shukangbao.ai.chat;

import shukangbao.ai.ocr.LocalImageOCRProcessor;

import java.io.File;
import java.util.logging.Logger;

public class OcrService {

    private static final Logger LOGGER = Logger.getLogger(OcrService.class.getName());

    private OcrService() {
    }

    public static String recognize(File imageFile) {
        try {
            if (imageFile == null || !imageFile.exists() || !imageFile.isFile()) {
                LOGGER.warning("OCR image file is invalid");
                return "";
            }

            LOGGER.info("开始识别图片: " + imageFile.getAbsolutePath()
                    + ", 大小: " + imageFile.length() + " bytes");

            LocalImageOCRProcessor ocrProcessor = new LocalImageOCRProcessor();
            String result = ocrProcessor.processLocalFile(imageFile.getAbsolutePath());
            if (result == null || result.trim().isEmpty()) {
                LOGGER.warning("OCR result is empty");
                return "";
            }

            return result;
        } catch (Exception e) {
            LOGGER.severe("OCR failed: " + e.getMessage());
            return "";
        }
    }
}
