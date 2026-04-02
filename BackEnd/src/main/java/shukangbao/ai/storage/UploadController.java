package shukangbao.ai.storage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import shukangbao.ai.auth.ApiResponse;
import shukangbao.ai.database.OrganProfileService;
import shukangbao.ai.database.Report;
import shukangbao.ai.database.ReportImage;
import shukangbao.ai.database.ReportRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 上传接口控制器
 */
@RestController
@RequestMapping("/api/upload")
public class UploadController {

    @Autowired
    private UploadService uploadService;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private OrganProfileService organProfileService;

    /**
     * 上传报告
     *
     * POST /api/upload
     * Content-Type: multipart/form-data
     *
     * @param memberId   成员ID
     * @param reportType 报告类型
     * @param reportDate 报告日期，格式 yyyy-MM-dd
     * @param files      上传的图片文件列表
     */
    @PostMapping
    public ResponseEntity<?> uploadReport(
            @RequestParam("memberId") Long memberId,
            @RequestParam("reportType") String reportType,
            @RequestParam(value = "reportDate", required = false) String reportDate,
            @RequestParam("files") List<MultipartFile> files) {

        try {
            if (files == null || files.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error(400, "No files uploaded"));
            }

            Report report = uploadService.uploadReport(memberId, reportType, reportDate, files);

            Map<String, Object> data = new HashMap<>();
            data.put("reportId", report.getId());
            data.put("status", report.getStatus());
            data.put("imageCount", files.size());

            return ResponseEntity.ok(ApiResponse.success("Upload successful", data));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(400, e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error(500, "Upload failed: " + e.getMessage()));
        }
    }

    /**
     * 重新运行 aiprof 器官画像分析，从数据库读取结构化数据
     *
     * POST /api/upload/rerun-aiprof?reportId=xxx
     */
    @PostMapping("/rerun-aiprof")
    public ResponseEntity<?> rerunAiprof(@RequestParam("reportId") Long reportId) {
        try {
            Report report = reportRepository.findById(reportId).orElse(null);
            if (report == null) {
                return ResponseEntity.badRequest().body(ApiResponse.error(400, "Report not found"));
            }
            String structuredJson = report.getStructuredData();
            if (structuredJson == null || structuredJson.isEmpty()) {
                return ResponseEntity.badRequest().body(ApiResponse.error(400, "No structured data"));
            }
            organProfileService.updateOrganProfiles(reportId, structuredJson, report.getReportType());
            return ResponseEntity.ok(ApiResponse.success("aiprof completed", null));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error(500, "aiprof failed: " + e.getMessage()));
        }
    }

    /**
     * 获取成员的报告列表
     *
     * GET /api/upload/reports?memberId=xxx
     */
    @GetMapping("/reports")
    public ResponseEntity<?> getReports(@RequestParam("memberId") Long memberId) {
        try {
            List<Report> reports = uploadService.getReportsByMemberWithImages(memberId);

            List<ReportItem> items = new ArrayList<>();
            for (Report report : reports) {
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

                List<ReportImage> images = report.getImages();
                if (images != null && !images.isEmpty()) {
                    item.filePath = images.get(0).getFilePath();
                    item.fileName = images.get(0).getFilePath();
                }

                items.add(item);
            }

            return ResponseEntity.ok(new ReportListResponse(200, "Success", items));

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new ReportListResponse(500, "Failed: " + e.getMessage(), null));
        }
    }

    /**
     * 获取报告详情
     * GET /api/upload/reports/{reportId}
     */
    @GetMapping("/reports/{reportId}")
    public ResponseEntity<?> getReportDetail(@PathVariable Long reportId) {
        try {
            Report report = reportRepository.findById(reportId).orElse(null);
            if (report == null) {
                return ResponseEntity.status(404)
                        .body(ApiResponse.error(404, "报告不存在: " + reportId));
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

            System.out.println("报告ID: " + reportId);
            System.out.println("reportSummary: " + report.getReportSummary());
            System.out.println("reportSummary is null? " + (report.getReportSummary() == null));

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

            return ResponseEntity.ok(ApiResponse.success("获取成功", data));

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error(500, "获取详情失败: " + e.getMessage()));
        }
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
    }

    public static class ReportListResponse {
        private int code;
        private String msg;
        private List<ReportItem> data;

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
