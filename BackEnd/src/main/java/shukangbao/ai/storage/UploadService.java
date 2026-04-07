package shukangbao.ai.storage;

import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import shukangbao.ai.database.Member;
import shukangbao.ai.database.MemberRepository;
import shukangbao.ai.database.Report;
import shukangbao.ai.database.ReportImage;
import shukangbao.ai.database.ReportImageRepository;
import shukangbao.ai.database.ReportRepository;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Service
public class UploadService {

    private static final List<DateTimeFormatter> REPORT_DATE_FORMATTERS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("yyyy年MM月dd日")
    );

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private ReportImageRepository reportImageRepository;

    @Autowired
    private UploadAsyncService uploadAsyncService;

    @Transactional
    public Report uploadReport(Long memberId, Long accountId, String reportType, String reportDate, List<MultipartFile> files)
            throws IOException {

        Member member = memberRepository.findByIdAndAccountId(memberId, accountId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found: " + memberId));

        Report report = new Report();
        report.setMember(member);
        report.setReportType(reportType);
        report.setReportDate(parseReportDate(reportDate));
        report.setStatus(shukangbao.ai.database.ReportService.STATUS_PENDING);
        report = reportRepository.save(report);

        LocalDate date = report.getReportDate() != null ? report.getReportDate() : LocalDate.now();
        List<ReportImage> images = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            String relativePath = fileStorageService.store(file, accountId, memberId, date);

            ReportImage image = new ReportImage();
            image.setReport(report);
            image.setFilePath(relativePath);
            image.setPageIndex(i);
            images.add(reportImageRepository.save(image));
        }

        report.setImages(images);
        Long reportId = report.getId();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    uploadAsyncService.processReportAsync(reportId, reportType);
                }
            });
        } else {
            uploadAsyncService.processReportAsync(reportId, reportType);
        }
        return report;
    }

    public List<Report> getReportsByMember(Long memberId, Long accountId) {
        return reportRepository.findByMemberIdAndMemberAccountId(memberId, accountId);
    }

    public List<ReportImage> getReportImages(Long reportId) {
        return reportImageRepository.findByReportIdOrderByPageIndex(reportId);
    }

    @Transactional(readOnly = true)
    public List<Report> getReportsByMemberWithImages(Long memberId, Long accountId) {
        List<Report> reports = reportRepository.findByMemberIdAndMemberAccountId(memberId, accountId);
        for (Report report : reports) {
            Hibernate.initialize(report.getImages());
        }
        return reports;
    }

    private LocalDate parseReportDate(String reportDate) {
        if (reportDate == null || reportDate.isBlank()) {
            return LocalDate.now();
        }

        String normalized = reportDate.trim();
        for (DateTimeFormatter formatter : REPORT_DATE_FORMATTERS) {
            try {
                return LocalDate.parse(normalized, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }

        throw new IllegalArgumentException("Invalid reportDate");
    }
}
