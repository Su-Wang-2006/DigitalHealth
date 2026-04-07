package shukangbao.ai.storage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import shukangbao.ai.auth.ApiResponse;
import shukangbao.ai.auth.AuthConstants;
import shukangbao.ai.database.OrganProfileService;
import shukangbao.ai.database.OrganReportRefRepository;
import shukangbao.ai.database.Report;
import shukangbao.ai.database.ReportImage;
import shukangbao.ai.database.ReportRepository;
import shukangbao.ai.database.ReportService;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/upload")
public class UploadController {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    @Autowired
    private UploadService uploadService;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private OrganProfileService organProfileService;

    @Autowired
    private OrganReportRefRepository organReportRefRepository;

    @PostMapping
    public ResponseEntity<?> uploadReport(
            @RequestAttribute(AuthConstants.CURRENT_USER_ID_ATTR) Long currentUserId,
            @RequestParam("memberId") Long memberId,
            @RequestParam("reportType") String reportType,
            @RequestParam(value = "reportDate", required = false) String reportDate,
            @RequestParam("files") List<MultipartFile> files) throws Exception {

        if (files == null || files.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.error(400, "No files uploaded"));
        }

        Report report = uploadService.uploadReport(memberId, currentUserId, reportType, reportDate, files);
        Map<String, Object> data = new HashMap<>();
        data.put("reportId", report.getId());
        data.put("status", report.getStatus());
        data.put("imageCount", files.size());
        data.put("processingStage", report.getStatus());
        data.put("structuredReady", false);
        data.put("aiSummaryReady", false);
        data.put("portraitReady", false);
        data.put("isCompleted", false);
        return ResponseEntity.ok(ApiResponse.success("Upload successful", data));
    }

    @PostMapping("/rerun-aiprof")
    public ResponseEntity<?> rerunAiprof(
            @RequestAttribute(AuthConstants.CURRENT_USER_ID_ATTR) Long currentUserId,
            @RequestParam("reportId") Long reportId) {
        Report report = reportRepository.findByIdAndMemberAccountId(reportId, currentUserId).orElse(null);
        if (report == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error(400, "Report not found"));
        }

        String structuredJson = report.getStructuredData();
        if (structuredJson == null || structuredJson.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.error(400, "No structured data"));
        }

        organProfileService.updateOrganProfiles(reportId, structuredJson, report.getReportType());
        return ResponseEntity.ok(ApiResponse.success("aiprof completed", null));
    }

    @GetMapping("/reports")
    public ResponseEntity<?> getReports(
            @RequestAttribute(AuthConstants.CURRENT_USER_ID_ATTR) Long currentUserId,
            @RequestParam("memberId") Long memberId) {
        List<Report> reports = uploadService.getReportsByMemberWithImages(memberId, currentUserId);

        List<ReportItem> items = new ArrayList<>();
        for (Report report : reports) {
            items.add(toReportItem(report, memberId));
        }

        return ResponseEntity.ok(new ReportListResponse(200, "Success", items));
    }

    @GetMapping("/reports/{reportId}")
    public ResponseEntity<?> getReportDetail(
            @RequestAttribute(AuthConstants.CURRENT_USER_ID_ATTR) Long currentUserId,
            @PathVariable Long reportId) {
        Report report = reportRepository.findByIdAndMemberAccountId(reportId, currentUserId).orElse(null);
        if (report == null) {
            return ResponseEntity.status(404).body(ApiResponse.error(404, "报告不存在: " + reportId));
        }

        List<ReportImage> images = uploadService.getReportImages(reportId);
        List<String> imagePaths = new ArrayList<>();
        List<String> imageNames = new ArrayList<>();
        if (images != null) {
            for (ReportImage image : images) {
                String relativePath = image.getFilePath();
                imagePaths.add(toPublicStorageUrl(relativePath));
                imageNames.add(extractFileName(relativePath));
            }
        }

        ReportDetailData data = new ReportDetailData();
        data.setId(report.getId());
        data.setMemberId(report.getMember().getId());
        data.setReportType(report.getReportType());
        data.setReportDate(formatDate(report.getReportDate()));
        data.setFileName(String.join(",", imageNames));
        data.setFilePath(String.join(",", imagePaths));
        data.setImageNames(imageNames);
        data.setImagePaths(imagePaths);
        data.setHospitalName(report.getHospitalName());
        data.setDepartment(report.getDepartment());
        data.setDiagnosis(report.getDiagnosis());
        data.setStatus(report.getStatus());
        data.setAiSummary(report.getReportSummary());
        data.setStructuredData(report.getStructuredData());
        data.setUploadTime(report.getCreatedAt() != null ? report.getCreatedAt().toString() : null);
        data.setProcessingStage(report.getStatus());
        data.setStructuredReady(hasText(report.getStructuredData()));
        data.setAiSummaryReady(hasText(report.getReportSummary()));
        data.setPortraitReady(organReportRefRepository.existsByReportId(report.getId()));
        data.setCompleted(ReportService.STATUS_COMPLETED.equals(report.getStatus()));
        return ResponseEntity.ok(ApiResponse.success("获取成功", data));
    }

    private ReportItem toReportItem(Report report, Long memberId) {
        ReportItem item = new ReportItem();
        item.setId(report.getId());
        item.setMemberId(memberId);
        item.setReportType(report.getReportType());
        item.setReportDate(formatDate(report.getReportDate()));
        item.setHospitalName(report.getHospitalName());
        item.setDepartment(report.getDepartment());
        item.setDiagnosis(report.getDiagnosis());
        item.setStatus(report.getStatus());
        item.setAiSummary(report.getReportSummary());
        item.setUploadTime(report.getCreatedAt() != null ? report.getCreatedAt().toString() : null);
        item.setProcessingStage(report.getStatus());
        item.setStructuredReady(hasText(report.getStructuredData()));
        item.setAiSummaryReady(hasText(report.getReportSummary()));
        item.setPortraitReady(organReportRefRepository.existsByReportId(report.getId()));
        item.setCompleted(ReportService.STATUS_COMPLETED.equals(report.getStatus()));

        List<ReportImage> images = report.getImages();
        if (images != null && !images.isEmpty()) {
            String relativePath = images.get(0).getFilePath();
            String imagePath = toPublicStorageUrl(relativePath);
            String imageName = extractFileName(relativePath);
            item.setFilePath(imagePath);
            item.setFileName(imageName);
            item.setPreviewImagePath(imagePath);
            item.setPreviewImageName(imageName);
        }
        return item;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String formatDate(LocalDate date) {
        return date == null ? null : DATE_FORMATTER.format(date);
    }

    private String toPublicStorageUrl(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return null;
        }
        String normalized = relativePath.replace("\\", "/");
        String publicPath = normalized.startsWith("/storage/") ? normalized : "/storage/" + normalized;
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(publicPath)
                .build()
                .toUriString();
    }

    private String extractFileName(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return null;
        }
        String normalized = relativePath.replace("\\", "/");
        int index = normalized.lastIndexOf('/');
        return index >= 0 ? normalized.substring(index + 1) : normalized;
    }

    public static class ReportItem {
        private Long id;
        private Long memberId;
        private String reportType;
        private String reportDate;
        private String fileName;
        private String filePath;
        private String previewImageName;
        private String previewImagePath;
        private String hospitalName;
        private String department;
        private String diagnosis;
        private String status;
        private String aiSummary;
        private String uploadTime;
        private String processingStage;
        private boolean structuredReady;
        private boolean aiSummaryReady;
        private boolean portraitReady;
        private boolean isCompleted;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public Long getMemberId() {
            return memberId;
        }

        public void setMemberId(Long memberId) {
            this.memberId = memberId;
        }

        public String getReportType() {
            return reportType;
        }

        public void setReportType(String reportType) {
            this.reportType = reportType;
        }

        public String getReportDate() {
            return reportDate;
        }

        public void setReportDate(String reportDate) {
            this.reportDate = reportDate;
        }

        public String getFileName() {
            return fileName;
        }

        public void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public String getFilePath() {
            return filePath;
        }

        public void setFilePath(String filePath) {
            this.filePath = filePath;
        }

        public String getPreviewImageName() {
            return previewImageName;
        }

        public void setPreviewImageName(String previewImageName) {
            this.previewImageName = previewImageName;
        }

        public String getPreviewImagePath() {
            return previewImagePath;
        }

        public void setPreviewImagePath(String previewImagePath) {
            this.previewImagePath = previewImagePath;
        }

        public String getHospitalName() {
            return hospitalName;
        }

        public void setHospitalName(String hospitalName) {
            this.hospitalName = hospitalName;
        }

        public String getDepartment() {
            return department;
        }

        public void setDepartment(String department) {
            this.department = department;
        }

        public String getDiagnosis() {
            return diagnosis;
        }

        public void setDiagnosis(String diagnosis) {
            this.diagnosis = diagnosis;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getAiSummary() {
            return aiSummary;
        }

        public void setAiSummary(String aiSummary) {
            this.aiSummary = aiSummary;
        }

        public String getUploadTime() {
            return uploadTime;
        }

        public void setUploadTime(String uploadTime) {
            this.uploadTime = uploadTime;
        }

        public String getProcessingStage() {
            return processingStage;
        }

        public void setProcessingStage(String processingStage) {
            this.processingStage = processingStage;
        }

        public boolean isStructuredReady() {
            return structuredReady;
        }

        public void setStructuredReady(boolean structuredReady) {
            this.structuredReady = structuredReady;
        }

        public boolean isAiSummaryReady() {
            return aiSummaryReady;
        }

        public void setAiSummaryReady(boolean aiSummaryReady) {
            this.aiSummaryReady = aiSummaryReady;
        }

        public boolean isPortraitReady() {
            return portraitReady;
        }

        public void setPortraitReady(boolean portraitReady) {
            this.portraitReady = portraitReady;
        }

        public boolean isCompleted() {
            return isCompleted;
        }

        public void setCompleted(boolean completed) {
            isCompleted = completed;
        }
    }

    public static class ReportDetailData {
        private Long id;
        private Long memberId;
        private String reportType;
        private String reportDate;
        private String fileName;
        private String filePath;
        private List<String> imageNames;
        private List<String> imagePaths;
        private String hospitalName;
        private String department;
        private String diagnosis;
        private String status;
        private String aiSummary;
        private String structuredData;
        private String uploadTime;
        private String processingStage;
        private boolean structuredReady;
        private boolean aiSummaryReady;
        private boolean portraitReady;
        private boolean isCompleted;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public Long getMemberId() {
            return memberId;
        }

        public void setMemberId(Long memberId) {
            this.memberId = memberId;
        }

        public String getReportType() {
            return reportType;
        }

        public void setReportType(String reportType) {
            this.reportType = reportType;
        }

        public String getReportDate() {
            return reportDate;
        }

        public void setReportDate(String reportDate) {
            this.reportDate = reportDate;
        }

        public String getFileName() {
            return fileName;
        }

        public void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public String getFilePath() {
            return filePath;
        }

        public void setFilePath(String filePath) {
            this.filePath = filePath;
        }

        public List<String> getImageNames() {
            return imageNames;
        }

        public void setImageNames(List<String> imageNames) {
            this.imageNames = imageNames;
        }

        public List<String> getImagePaths() {
            return imagePaths;
        }

        public void setImagePaths(List<String> imagePaths) {
            this.imagePaths = imagePaths;
        }

        public String getHospitalName() {
            return hospitalName;
        }

        public void setHospitalName(String hospitalName) {
            this.hospitalName = hospitalName;
        }

        public String getDepartment() {
            return department;
        }

        public void setDepartment(String department) {
            this.department = department;
        }

        public String getDiagnosis() {
            return diagnosis;
        }

        public void setDiagnosis(String diagnosis) {
            this.diagnosis = diagnosis;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getAiSummary() {
            return aiSummary;
        }

        public void setAiSummary(String aiSummary) {
            this.aiSummary = aiSummary;
        }

        public String getStructuredData() {
            return structuredData;
        }

        public void setStructuredData(String structuredData) {
            this.structuredData = structuredData;
        }

        public String getUploadTime() {
            return uploadTime;
        }

        public void setUploadTime(String uploadTime) {
            this.uploadTime = uploadTime;
        }

        public String getProcessingStage() {
            return processingStage;
        }

        public void setProcessingStage(String processingStage) {
            this.processingStage = processingStage;
        }

        public boolean isStructuredReady() {
            return structuredReady;
        }

        public void setStructuredReady(boolean structuredReady) {
            this.structuredReady = structuredReady;
        }

        public boolean isAiSummaryReady() {
            return aiSummaryReady;
        }

        public void setAiSummaryReady(boolean aiSummaryReady) {
            this.aiSummaryReady = aiSummaryReady;
        }

        public boolean isPortraitReady() {
            return portraitReady;
        }

        public void setPortraitReady(boolean portraitReady) {
            this.portraitReady = portraitReady;
        }

        public boolean isCompleted() {
            return isCompleted;
        }

        public void setCompleted(boolean completed) {
            isCompleted = completed;
        }
    }

    public static class ReportListResponse {
        private final int code;
        private final String msg;
        private final List<ReportItem> data;

        public ReportListResponse(int code, String msg, List<ReportItem> data) {
            this.code = code;
            this.msg = msg;
            this.data = data;
        }

        public int getCode() {
            return code;
        }

        public String getMsg() {
            return msg;
        }

        public List<ReportItem> getData() {
            return data;
        }
    }
}
