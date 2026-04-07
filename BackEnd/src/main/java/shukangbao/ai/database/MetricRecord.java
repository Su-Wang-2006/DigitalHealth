package shukangbao.ai.database;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "metric_records", indexes = {
        @Index(name = "idx_metric_member_name_time", columnList = "member_id, metric_name, report_created_at"),
        @Index(name = "idx_metric_report", columnList = "report_id")
})
public class MetricRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id", nullable = false)
    private Report report;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(name = "metric_name", nullable = false, length = 100)
    private String metricName;

    @Column(name = "metric_value", length = 100)
    private String metricValue;

    @Column(name = "metric_unit", length = 50)
    private String metricUnit;

    @Column(name = "report_created_at", nullable = false)
    private LocalDateTime reportCreatedAt;

    @CreationTimestamp
    @Column(name = "extracted_at", updatable = false)
    private LocalDateTime extractedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Report getReport() {
        return report;
    }

    public void setReport(Report report) {
        this.report = report;
    }

    public Member getMember() {
        return member;
    }

    public void setMember(Member member) {
        this.member = member;
    }

    public String getMetricName() {
        return metricName;
    }

    public void setMetricName(String metricName) {
        this.metricName = metricName;
    }

    public String getMetricValue() {
        return metricValue;
    }

    public void setMetricValue(String metricValue) {
        this.metricValue = metricValue;
    }

    public String getMetricUnit() {
        return metricUnit;
    }

    public void setMetricUnit(String metricUnit) {
        this.metricUnit = metricUnit;
    }

    public LocalDateTime getReportCreatedAt() {
        return reportCreatedAt;
    }

    public void setReportCreatedAt(LocalDateTime reportCreatedAt) {
        this.reportCreatedAt = reportCreatedAt;
    }

    public LocalDateTime getExtractedAt() {
        return extractedAt;
    }

    public void setExtractedAt(LocalDateTime extractedAt) {
        this.extractedAt = extractedAt;
    }
}
