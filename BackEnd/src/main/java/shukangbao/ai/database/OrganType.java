package shukangbao.ai.database;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "organ_types", uniqueConstraints = {
        @UniqueConstraint(columnNames = { "member_id", "type_name" })
})
public class OrganType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(name = "type_name", nullable = false, length = 50)
    private String typeName; // 大类名称：头部、颈部、五官、胸部、腹部、生殖、四肢、全身

    @Column(nullable = false, length = 20)
    private String status = "暂无数据"; // 大类状态：良好, 暂无数据, 健康提醒

    @Column(name = "type_summary", columnDefinition = "TEXT")
    private String typeSummary; // AI 给这个大类生成的综合建议

    @OneToMany(mappedBy = "organType", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrganProfile> organProfiles;

    // Getters and Setters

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
