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
import shukangbao.ai.auth.ApiResponse;
import shukangbao.ai.auth.AuthConstants;
import shukangbao.ai.database.OrganProfileService;
import shukangbao.ai.database.OrganReportRefRepository;
import shukangbao.ai.database.Report;
import shukangbao.ai.database.ReportImage;
import shukangbao.ai.database.ReportRepository;
import shukangbao.ai.database.ReportService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/upload")
public class UploadController {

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
        StringBuilder filePathBuilder = new StringBuilder();
        if (images != null && !images.isEmpty()) {
            for (int i = 0; i < images.size(); i++) {
                if (i > 0) {
                    filePathBuilder.append(",");
                }
                filePathBuilder.append(images.get(i).getFilePath());
            }
        }
        String filePaths = filePathBuilder.toString();

        Map<String, Object> data = new HashMap<>();
        data.put("id", report.getId());
        data.put("memberId", report.getMember().getId());
        data.put("reportType", report.getReportType());
        data.put("reportDate", report.getReportDate());
        data.put("fileName", filePaths);
        data.put("filePath", filePaths);
        data.put("hospitalName", report.getHospitalName());
        data.put("department", report.getDepartment());
        data.put("diagnosis", report.getDiagnosis());
        data.put("status", report.getStatus());
        data.put("aiSummary", report.getReportSummary());
        data.put("structuredData", report.getStructuredData());
        data.put("uploadTime", report.getCreatedAt() != null ? report.getCreatedAt().toString() : null);
        data.put("processingStage", report.getStatus());
        data.put("structuredReady", hasText(report.getStructuredData()));
        data.put("aiSummaryReady", hasText(report.getReportSummary()));
        data.put("portraitReady", organReportRefRepository.existsByReportId(report.getId()));
        data.put("isCompleted", ReportService.STATUS_COMPLETED.equals(report.getStatus()));
        return ResponseEntity.ok(ApiResponse.success("获取成功", data));
    }

    private ReportItem toReportItem(Report report, Long memberId) {
        ReportItem item = new ReportItem();
        item.id = report.getId();
        item.memberId = memberId;
        item.reportType = report.getReportType();
        item.reportDate = report.getReportDate();
        item.hospitalName = report.getHospitalName();
        item.department = report.getDepartment();
        item.diagnosis = report.getDiagnosis();
        item.status = report.getStatus();
        item.aiSummary = report.getReportSummary();
        item.uploadTime = report.getCreatedAt() != null ? report.getCreatedAt().toString() : null;
        item.processingStage = report.getStatus();
        item.structuredReady = hasText(report.getStructuredData());
        item.aiSummaryReady = hasText(report.getReportSummary());
        item.portraitReady = organReportRefRepository.existsByReportId(report.getId());
        item.isCompleted = ReportService.STATUS_COMPLETED.equals(report.getStatus());

        List<ReportImage> images = report.getImages();
        if (images != null && !images.isEmpty()) {
            item.filePath = images.get(0).getFilePath();
            item.fileName = images.get(0).getFilePath();
        }
        return item;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public static class ReportItem {
        public Long id;
        public Long memberId;
        public String reportType;
        public String reportDate;
        public String fileName;
        public String filePath;
        public String hospitalName;
        public String department;
        public String diagnosis;
        public String status;
        public String aiSummary;
        public String uploadTime;
        public String processingStage;
        public boolean structuredReady;
        public boolean aiSummaryReady;
        public boolean portraitReady;
        public boolean isCompleted;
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
