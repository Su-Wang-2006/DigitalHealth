package shukangbao.ai.database;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "organ_profiles", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"organ_type_id", "organ_name"})
}, indexes = {
        @Index(name = "idx_organ_profiles_type", columnList = "organ_type_id")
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

    @Column(columnDefinition = "LONGTEXT")
    private String summary;

    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "organProfile", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrganReportRef> reportRefs;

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
