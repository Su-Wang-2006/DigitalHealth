package shukangbao.ai.database;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ReportRepository extends JpaRepository<Report, Long> {
    List<Report> findByMemberId(Long memberId);

    List<Report> findByMemberIdAndReportType(Long memberId, String reportType);

    List<Report> findByMemberIdAndMemberAccountId(Long memberId, Long accountId);

    Optional<Report> findByIdAndMemberAccountId(Long id, Long accountId);

    Optional<Report> findTopByMemberIdAndMemberAccountIdOrderByCreatedAtDesc(Long memberId, Long accountId);
}
