package shukangbao.ai.database;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "organ_profiles", uniqueConstraints = {
        @UniqueConstraint(columnNames = { "organ_type_id", "organ_name" })
})
public class OrganProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organ_type_id", nullable = false)
    private OrganType organType;

    @Column(name = "organ_name", nullable = false, length = 50)
    private String organName;

    @Column(columnDefinition = "TEXT")
    private String summary; // AI 生成的器官健康综述 JSON

    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "organProfile", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrganReportRef> reportRefs;

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public OrganType getOrganType() {
        return organType;
    }

    public void setOrganType(OrganType organType) {
        this.organType = organType;
    }

    public String getOrganName() {
        return organName;
    }

    public void setOrganName(String organName) {
        this.organName = organName;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<OrganReportRef> getReportRefs() {
        return reportRefs;
    }

    public void setReportRefs(List<OrganReportRef> reportRefs) {
        this.reportRefs = reportRefs;
    }
}