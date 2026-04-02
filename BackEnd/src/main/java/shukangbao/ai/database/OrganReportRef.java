package shukangbao.ai.database;

import jakarta.persistence.*;

@Entity
@Table(name = "organ_report_refs")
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

    // Getters and Setters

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
