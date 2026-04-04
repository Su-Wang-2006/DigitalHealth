package shukangbao.ai.database;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "organ_report_refs", indexes = {
        @Index(name = "idx_organ_report_refs_profile", columnList = "organ_profile_id"),
        @Index(name = "idx_organ_report_refs_report", columnList = "report_id")
})
public class OrganReportRef {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organ_profile_id", nullable = false)
    private OrganProfile organProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id", nullable = false)
    private Report report;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public OrganProfile getOrganProfile() {
        return organProfile;
    }

    public void setOrganProfile(OrganProfile organProfile) {
        this.organProfile = organProfile;
    }

    public Report getReport() {
        return report;
    }

    public void setReport(Report report) {
        this.report = report;
    }
}
