package shukangbao.ai.metric;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import shukangbao.ai.database.Member;
import shukangbao.ai.database.MetricRecord;
import shukangbao.ai.database.MetricRecordRepository;
import shukangbao.ai.database.Report;
import shukangbao.ai.database.ReportRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

@Service
public class MetricService {

    private static final Logger logger = Logger.getLogger(MetricService.class.getName());

    private final MetricExtractor extractor = new MetricExtractor();

    @Autowired
    private MetricRecordRepository metricRecordRepository;

    @Autowired
    private ReportRepository reportRepository;

    @Transactional
    public void extractAndStoreFromStructuredJson(Report report, String structuredJson) {
        if (report == null || structuredJson == null || structuredJson.trim().isEmpty()) {
            logger.info("[MetricService] skip extract: report or json empty");
            return;
        }

        logger.info("[MetricService] start extract, json chars=" + structuredJson.length());
        List<MetricExtractor.MetricValue> values = extractor.extractFromJsonString(structuredJson);
        if (values.isEmpty()) {
            logger.info("[MetricService] extracted metrics: 0");
            return;
        }

        Member member = report.getMember();
        if (member == null || member.getId() == null) {
            return;
        }

        LocalDateTime reportCreatedAt = report.getCreatedAt();
        if (reportCreatedAt == null) {
            reportCreatedAt = LocalDateTime.now();
        }

        LocalDateTime cutoff = reportCreatedAt.minusYears(1);
        Set<String> cleanedMetrics = new HashSet<>();

        for (MetricExtractor.MetricValue mv : values) {
            if (mv.metricName == null || mv.metricName.isEmpty()) {
                continue;
            }
            if (mv.metricValue == null || mv.metricValue.trim().isEmpty()) {
                continue;
            }

            if (!cleanedMetrics.contains(mv.metricName)) {
                metricRecordRepository.deleteByMemberIdAndMetricNameAndReportCreatedAtBefore(
                        member.getId(),
                        mv.metricName,
                        cutoff
                );
                cleanedMetrics.add(mv.metricName);
            }

            metricRecordRepository.deleteByReportIdAndMetricName(report.getId(), mv.metricName);

            MetricRecord record = new MetricRecord();
            record.setReport(report);
            record.setMember(member);
            record.setMetricName(mv.metricName);
            record.setMetricValue(mv.metricValue);
            record.setMetricUnit(mv.metricUnit);
            record.setReportCreatedAt(reportCreatedAt);

            metricRecordRepository.save(record);
        }

        logger.info("[MetricService] extracted metrics: " + values.size());
    }

    @Transactional(readOnly = true)
    public List<MetricGroupDTO> getLatestMetricsByMember(Long memberId, int perMetricLimit) {
        if (memberId == null) {
            return new ArrayList<>();
        }

        List<MetricRecord> records = metricRecordRepository
                .findByMemberIdOrderByReportCreatedAtDesc(memberId);

        Map<String, MetricGroupDTO> groupMap = new LinkedHashMap<>();
        for (MetricRecord record : records) {
            String name = record.getMetricName();
            if (name == null || name.isEmpty()) {
                continue;
            }

            MetricGroupDTO group = groupMap.get(name);
            if (group == null) {
                group = new MetricGroupDTO();
                group.metricName = name;
                group.unit = record.getMetricUnit();
                group.values = new ArrayList<>();
                groupMap.put(name, group);
            } else if ((group.unit == null || group.unit.isBlank())
                    && record.getMetricUnit() != null
                    && !record.getMetricUnit().isBlank()) {
                group.unit = record.getMetricUnit();
            }

            if (group.values.size() >= perMetricLimit) {
                continue;
            }

            MetricValueDTO value = new MetricValueDTO();
            value.value = record.getMetricValue();
            value.time = record.getReportCreatedAt();
            group.values.add(value);
        }

        return new ArrayList<>(groupMap.values());
    }

    @Transactional
    public void addManualMetric(Long currentUserId, Member member, String metricName, String metricValue, String metricUnit) {
        if (member == null || member.getId() == null) {
            throw new IllegalArgumentException("成员不存在");
        }

        String safeName = metricName == null ? "" : metricName.trim();
        String safeValue = metricValue == null ? "" : metricValue.trim();
        String safeUnit = metricUnit == null ? "" : metricUnit.trim();

        if (safeName.isEmpty()) {
            throw new IllegalArgumentException("指标名称不能为空");
        }
        if (safeValue.isEmpty()) {
            throw new IllegalArgumentException("指标数值不能为空");
        }

        Report report = reportRepository
                .findTopByMemberIdAndMemberAccountIdOrderByCreatedAtDesc(member.getId(), currentUserId)
                .orElseThrow(() -> new IllegalStateException("当前成员暂无可关联的报告"));

        MetricRecord record = new MetricRecord();
        record.setReport(report);
        record.setMember(member);
        record.setMetricName(safeName);
        record.setMetricValue(safeValue);
        record.setMetricUnit(safeUnit.isEmpty() ? null : safeUnit);
        record.setReportCreatedAt(LocalDateTime.now());
        metricRecordRepository.save(record);
    }

    @Transactional
    public void addManualBloodPressure(Long currentUserId, Member member, String systolicValue, String diastolicValue, String metricUnit) {
        if (member == null || member.getId() == null) {
            throw new IllegalArgumentException("成员不存在");
        }

        String safeSystolic = systolicValue == null ? "" : systolicValue.trim();
        String safeDiastolic = diastolicValue == null ? "" : diastolicValue.trim();
        if (safeSystolic.isEmpty() || safeDiastolic.isEmpty()) {
            throw new IllegalArgumentException("收缩压和舒张压不能为空");
        }

        Report report = reportRepository
                .findTopByMemberIdAndMemberAccountIdOrderByCreatedAtDesc(member.getId(), currentUserId)
                .orElseThrow(() -> new IllegalStateException("当前成员暂无可关联的报告"));

        LocalDateTime now = LocalDateTime.now();
        String safeUnit = metricUnit == null || metricUnit.trim().isEmpty() ? "mmHg" : metricUnit.trim();
        saveManualMetricRecord(report, member, "收缩压", safeSystolic, safeUnit, now);
        saveManualMetricRecord(report, member, "舒张压", safeDiastolic, safeUnit, now);
    }

    private void saveManualMetricRecord(
            Report report,
            Member member,
            String metricName,
            String metricValue,
            String metricUnit,
            LocalDateTime reportCreatedAt
    ) {
        MetricRecord record = new MetricRecord();
        record.setReport(report);
        record.setMember(member);
        record.setMetricName(metricName);
        record.setMetricValue(metricValue);
        record.setMetricUnit(metricUnit == null || metricUnit.isBlank() ? null : metricUnit);
        record.setReportCreatedAt(reportCreatedAt);
        metricRecordRepository.save(record);
    }

    public static class MetricGroupDTO {
        public String metricName;
        public String unit;
        public List<MetricValueDTO> values;
    }

    public static class MetricValueDTO {
        public String value;
        public LocalDateTime time;
    }
}
