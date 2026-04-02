package shukangbao.ai.metric;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import shukangbao.ai.database.Member;
import shukangbao.ai.database.MetricRecord;
import shukangbao.ai.database.MetricRecordRepository;
import shukangbao.ai.database.Report;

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
