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

import java.util.List;

@Entity
@Table(name = "organ_types", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"member_id", "type_name"})
}, indexes = {
        @Index(name = "idx_organ_types_member", columnList = "member_id")
})
public class OrganType {

    public static final String STATUS_NO_DATA = "\u6682\u65e0\u6570\u636e";
    public static final String STATUS_GOOD = "\u826f\u597d";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(name = "type_name", nullable = false, length = 50)
    private String typeName;

    @Column(nullable = false, length = 20)
    private String status = STATUS_NO_DATA;

    @Column(name = "type_summary", columnDefinition = "LONGTEXT")
    private String typeSummary;

    @OneToMany(mappedBy = "organType", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrganProfile> organProfiles;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Member getMember() {
        return member;
    }

    public void setMember(Member member) {
        this.member = member;
    }

    public String getTypeName() {
        return typeName;
    }

    public void setTypeName(String typeName) {
        this.typeName = typeName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getTypeSummary() {
        return typeSummary;
    }

    public void setTypeSummary(String typeSummary) {
        this.typeSummary = typeSummary;
    }

    public List<OrganProfile> getOrganProfiles() {
        return organProfiles;
    }

    public void setOrganProfiles(List<OrganProfile> organProfiles) {
        this.organProfiles = organProfiles;
    }
}
