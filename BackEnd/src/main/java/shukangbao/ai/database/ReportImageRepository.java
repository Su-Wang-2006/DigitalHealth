package shukangbao.ai.database;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReportImageRepository extends JpaRepository<ReportImage, Long> {
    List<ReportImage> findByReportIdOrderByPageIndex(Long reportId);
}
