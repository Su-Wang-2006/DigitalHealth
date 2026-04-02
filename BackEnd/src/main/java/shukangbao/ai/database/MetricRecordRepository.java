package shukangbao.ai.database;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying; // 引入此包
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface MetricRecordRepository extends JpaRepository<MetricRecord, Long> {

    @Modifying // 必须添加
    void deleteByMemberIdAndMetricNameAndReportCreatedAtBefore(
            Long memberId,
            String metricName,
            java.time.LocalDateTime cutoff
    );

    @Modifying // 必须添加
    void deleteByReportIdAndMetricName(Long reportId, String metricName);

    List<MetricRecord> findByMemberIdOrderByReportCreatedAtDesc(Long memberId);
}