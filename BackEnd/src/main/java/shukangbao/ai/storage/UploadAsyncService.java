package shukangbao.ai.storage;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import shukangbao.ai.common.ReportType;
import shukangbao.ai.airep.DeepSeekClient;
import shukangbao.ai.database.OrganProfileService;
import shukangbao.ai.database.Report;
import shukangbao.ai.database.ReportImage;
import shukangbao.ai.database.ReportImageRepository;
import shukangbao.ai.database.ReportRepository;
import shukangbao.ai.database.ReportService;
import shukangbao.ai.metric.MetricService;
import shukangbao.ai.ocr.ConfigManager;
import shukangbao.ai.ocr.LocalImageOCRProcessor;
import shukangbao.ai.ocr.ReportProcessor;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.logging.Logger;

@Service
public class UploadAsyncService {

    private static final Logger LOGGER = Logger.getLogger(UploadAsyncService.class.getName());
    private static final int POST_PROCESS_RETRY_TIMES = 2;
    private static final long POST_PROCESS_RETRY_DELAY_MS = 500L;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private ReportImageRepository reportImageRepository;

    @Autowired
    private ReportService reportService;

    @Autowired
    private MetricService metricService;

    @Autowired
    private OrganProfileService organProfileService;

    @Autowired
    @Qualifier("uploadPostProcessExecutor")
    private Executor uploadPostProcessExecutor;

    @Async("uploadPipelineExecutor")
    public void processReportAsync(Long reportId, String reportType) {
        long startedAt = System.currentTimeMillis();
        try {
            Report report = reportRepository.findById(reportId).orElse(null);
            if (report == null) {
                return;
            }

            LOGGER.info(() -> String.format("[UploadPipeline] reportId=%d async pipeline started on %s",
                    reportId, Thread.currentThread().getName()));

            reportService.updateStatus(reportId, ReportService.STATUS_OCR_PROCESSING);
            LOGGER.info(() -> String.format("[UploadPipeline] reportId=%d stage=ocr_processing started", reportId));

            List<ReportImage> images = reportImageRepository.findByReportIdOrderByPageIndex(reportId);
            if (images.isEmpty()) {
                reportService.updateStatus(reportId, ReportService.STATUS_OCR_FAILED);
                return;
            }

            LocalImageOCRProcessor ocrProcessor = new LocalImageOCRProcessor();
            StringBuilder combinedOcr = new StringBuilder();
            for (ReportImage image : images) {
                Path absolutePath = fileStorageService.getAbsolutePath(image.getFilePath());
                String ocrResult = ocrProcessor.processLocalFile(absolutePath.toString());
                if (ocrResult != null && !ocrResult.isBlank()) {
                    combinedOcr.append(ocrResult).append("\n");
                }
            }

            if (combinedOcr.isEmpty()) {
                reportService.updateStatus(reportId, ReportService.STATUS_OCR_FAILED);
                return;
            }
            LOGGER.info(() -> String.format("[UploadPipeline] reportId=%d stage=ocr_processing finished, pages=%d",
                    reportId, images.size()));

            reportService.updateStatus(reportId, ReportService.STATUS_STRUCTURING);
            LOGGER.info(() -> String.format("[UploadPipeline] reportId=%d stage=structuring started", reportId));

            String templateContent = ConfigManager.TEMPLATES.get(reportType);
            if (!ConfigManager.hasTemplate(reportType)) {
                templateContent = ConfigManager.TEMPLATES.get(ReportType.DEFAULT_REPORT_TYPE);
            }

            ReportProcessor kimiProcessor = new ReportProcessor(
                    ConfigManager.KIMI_MODEL,
                    ConfigManager.KIMI_API_URL,
                    ConfigManager.KIMI_API_KEY,
                    shukangbao.ai.Utils.HTTP_CLIENT,
                    LOGGER,
                    new JSONObject(templateContent)
            );

            JSONObject ocrInput = new JSONObject();
            ocrInput.put("markdown", combinedOcr.toString());
            String structuredJson;
            try {
                structuredJson = kimiProcessor.process(ocrInput, "report_" + reportId);
            } catch (Exception kimiException) {
                reportService.updateStatus(reportId, ReportService.STATUS_STRUCTURING_FAILED);
                throw kimiException;
            }
            LOGGER.info(() -> String.format("[UploadPipeline] reportId=%d stage=structuring finished", reportId));

            reportService.saveOcrResult(reportId, combinedOcr.toString(), structuredJson);
            reportService.updateStatus(reportId, ReportService.STATUS_POST_PROCESSING);
            LOGGER.info(() -> String.format("[UploadPipeline] reportId=%d stage=post_processing started, branches=metric+summary+portrait",
                    reportId));

            CompletableFuture<Boolean> metricFuture = CompletableFuture.supplyAsync(() -> {
                LOGGER.info(() -> String.format("[UploadPipeline] reportId=%d branch=metric started on %s",
                        reportId, Thread.currentThread().getName()));
                try {
                    Report latestReport = reportRepository.findById(reportId).orElse(report);
                    runWithRetry(
                            () -> {
                                metricService.extractAndStoreFromStructuredJson(latestReport, structuredJson);
                                return true;
                            },
                            "metric extraction",
                            reportId
                    );
                    LOGGER.info(() -> String.format("[UploadPipeline] reportId=%d branch=metric finished", reportId));
                    return true;
                } catch (Exception metricException) {
                    LOGGER.warning("Metric extraction failed: " + metricException.getMessage());
                    return false;
                }
            }, uploadPostProcessExecutor);

            CompletableFuture<Boolean> summaryFuture = CompletableFuture.supplyAsync(() -> {
                LOGGER.info(() -> String.format("[UploadPipeline] reportId=%d branch=summary started on %s",
                        reportId, Thread.currentThread().getName()));
                try {
                    DeepSeekClient deepSeekClient = new DeepSeekClient();
                    JSONObject interpretResult = deepSeekClient.reportInterpret(new JSONObject(structuredJson), reportType);
                    if (interpretResult != null && "0000".equals(interpretResult.optString("code"))) {
                        runWithRetry(
                                () -> reportService.saveReportSummary(reportId, interpretResult.optString("data", "")),
                                "report summary save",
                                reportId
                        );
                        LOGGER.info(() -> String.format("[UploadPipeline] reportId=%d branch=summary finished", reportId));
                        return true;
                    }

                    LOGGER.warning("AI report interpretation failed: " +
                            (interpretResult == null ? "null response" : interpretResult.optString("msg", "unknown")));
                    return false;
                } catch (Exception interpretationException) {
                    LOGGER.warning("AI report interpretation failed: " + interpretationException.getMessage());
                    return false;
                }
            }, uploadPostProcessExecutor);

            CompletableFuture<Boolean> portraitFuture = CompletableFuture.supplyAsync(() -> {
                LOGGER.info(() -> String.format("[UploadPipeline] reportId=%d branch=portrait started on %s",
                        reportId, Thread.currentThread().getName()));
                try {
                    organProfileService.updateOrganProfiles(reportId, structuredJson, reportType);
                    LOGGER.info(() -> String.format("[UploadPipeline] reportId=%d branch=portrait finished", reportId));
                    return true;
                } catch (Exception organException) {
                    LOGGER.warning("Organ profile update failed: " + organException.getMessage());
                    return false;
                }
            }, uploadPostProcessExecutor);

            CompletableFuture.allOf(metricFuture, summaryFuture, portraitFuture).join();

            boolean metricSuccess = metricFuture.join();
            boolean summarySuccess = summaryFuture.join();
            boolean portraitSuccess = portraitFuture.join();

            if (metricSuccess && summarySuccess && portraitSuccess) {
                runWithRetry(
                        () -> reportService.updateStatus(reportId, ReportService.STATUS_COMPLETED),
                        "final status completed",
                        reportId
                );
                LOGGER.info(() -> String.format("[UploadPipeline] reportId=%d stage=completed totalMs=%d",
                        reportId, System.currentTimeMillis() - startedAt));
            } else if (!portraitSuccess) {
                runWithRetry(
                        () -> reportService.updateStatus(reportId, ReportService.STATUS_PORTRAIT_FAILED),
                        "final status portrait_failed",
                        reportId
                );
                LOGGER.warning(String.format(
                        "[UploadPipeline] reportId=%d stage=portrait_failed totalMs=%d metric=%s summary=%s portrait=%s",
                        reportId, System.currentTimeMillis() - startedAt, metricSuccess, summarySuccess, portraitSuccess
                ));
            } else {
                runWithRetry(
                        () -> reportService.updateStatus(reportId, ReportService.STATUS_PROCESSING_FAILED),
                        "final status processing_failed",
                        reportId
                );
                LOGGER.warning(String.format(
                        "[UploadPipeline] reportId=%d stage=processing_failed totalMs=%d metric=%s summary=%s portrait=%s",
                        reportId, System.currentTimeMillis() - startedAt, metricSuccess, summarySuccess, portraitSuccess
                ));
            }
        } catch (Exception exception) {
            LOGGER.severe("OCR processing failed: " + exception.getMessage());
            Report report = reportRepository.findById(reportId).orElse(null);
            if (report == null) {
                return;
            }

            String currentStatus = report.getStatus();
            if (!ReportService.STATUS_OCR_FAILED.equals(currentStatus)
                    && !ReportService.STATUS_STRUCTURING_FAILED.equals(currentStatus)
                    && !ReportService.STATUS_PORTRAIT_FAILED.equals(currentStatus)) {
                reportService.updateStatus(reportId, ReportService.STATUS_PROCESSING_FAILED);
            }
        }
    }

    private <T> T runWithRetry(RetryableSupplier<T> supplier, String actionName, Long reportId) throws Exception {
        int attempt = 0;
        while (true) {
            try {
                return supplier.get();
            } catch (Exception exception) {
                if (!isRetryablePersistenceIssue(exception) || attempt >= POST_PROCESS_RETRY_TIMES) {
                    throw exception;
                }
                attempt++;
                LOGGER.warning(String.format(
                        "[UploadPipeline] reportId=%d action=%s retry=%d reason=%s",
                        reportId, actionName, attempt, exception.getMessage()
                ));
                sleepQuietly(POST_PROCESS_RETRY_DELAY_MS * attempt);
            }
        }
    }

    private boolean isRetryablePersistenceIssue(Exception exception) {
        String message = exception.getMessage();
        if (message == null) {
            return false;
        }
        String normalized = message.toLowerCase();
        return normalized.contains("lock wait timeout")
                || normalized.contains("deadlock")
                || normalized.contains("could not execute batch")
                || normalized.contains("could not execute statement");
    }

    private void sleepQuietly(long millis) throws InterruptedException {
        Thread.sleep(millis);
    }

    @FunctionalInterface
    private interface RetryableSupplier<T> {
        T get() throws Exception;
    }
}
