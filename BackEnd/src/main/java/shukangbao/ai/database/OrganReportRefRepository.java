package shukangbao.ai.database;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrganReportRefRepository extends JpaRepository<OrganReportRef, Long> {

    boolean existsByReportId(Long reportId);
}
