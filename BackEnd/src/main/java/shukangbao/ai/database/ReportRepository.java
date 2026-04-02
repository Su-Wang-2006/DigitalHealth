package shukangbao.ai.database;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {
    List<Report> findByMemberId(Long memberId);

    List<Report> findByMemberIdAndReportType(Long memberId, String reportType);
}
