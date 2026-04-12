package shukangbao.ai.chat;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;
import shukangbao.ai.rag.VectorRAG;

import java.util.logging.Logger;

@Component
public class RagStartupInitializer {

    private static final Logger LOGGER = Logger.getLogger(RagStartupInitializer.class.getName());

    @PostConstruct
    public void init() {
        try {
            ChatSession.setRAGProvider(new VectorRAG());
            LOGGER.info("[RAG] provider initialized");
        } catch (OutOfMemoryError e) {
            LOGGER.warning("[RAG] initialization failed due to memory pressure: " + e.getMessage());
        } catch (Exception e) {
            LOGGER.warning("[RAG] initialization failed: " + e.getMessage());
        }
    }
}
