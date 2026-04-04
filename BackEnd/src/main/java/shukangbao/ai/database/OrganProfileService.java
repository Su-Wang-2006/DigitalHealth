package shukangbao.ai.database;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import shukangbao.ai.aiprof.HealthAnalyzer;
import shukangbao.ai.aiprof.LabelResult;
import shukangbao.ai.aiprof.OrganCategoryMap;
import shukangbao.ai.aiprof.OrganLabel;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * 器官画像服务。
 *
 * 为了避免并行后处理时长事务占锁，这里将流程拆成三段：
 * 1. 短事务准备器官画像、建立报告关联、收集历史数据
 * 2. 事务外调用 AI 生成器官分析
 * 3. 短事务回写画像结果和大类状态
 */
@Service
public class OrganProfileService {

    private static final Logger logger = Logger.getLogger(OrganProfileService.class.getName());

    @Autowired
    private OrganProfileRepository organProfileRepository;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private OrganTypeRepository organTypeRepository;

    private final TransactionTemplate transactionTemplate;

    @Autowired
    public OrganProfileService(PlatformTransactionManager transactionManager) {
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public void updateOrganProfiles(Long reportId, String structuredJson, String reportType) {
        logger.info("[OrganProfileService] 开始更新器官画像, reportId=" + reportId);

        Report report = reportRepository.findById(reportId).orElse(null);
        if (report == null) {
            logger.severe("报告不存在: " + reportId);
            return;
        }

        Member member = report.getMember();
        JSONObject jsonData = new JSONObject(structuredJson);
        List<LabelResult> organResults = OrganLabel.classify(jsonData, reportType);
        logger.info("识别到 " + organResults.size() + " 个器官");

        if (organResults.isEmpty()) {
            logger.warning("未识别到任何器官，跳过画像更新");
            return;
        }

        for (LabelResult result : organResults) {
            try {
                OrganAnalysisPreparation preparation = prepareOrganAnalysis(reportId, member, result);
                if (preparation == null) {
                    continue;
                }

                int reportCount = preparation.merged.subrep.length();
                logger.info("正在为器官 [" + preparation.organName + "] 聚合 " + reportCount + " 份报告进行分析...");

                List<LabelResult> singleList = new ArrayList<>();
                singleList.add(preparation.merged);
                JSONObject organAnalysis = HealthAnalyzer.analysis(singleList);

                saveOrganAnalysis(preparation, organAnalysis);
                logger.info("器官 [" + preparation.organName + "] 画像更新完成");
            } catch (Exception exception) {
                logger.severe("器官 [" + result.organ + "] 画像更新失败: " + exception.getMessage());
                throw exception;
            }
        }

        logger.info("[OrganProfileService] 器官画像更新完成");
    }

    private OrganAnalysisPreparation prepareOrganAnalysis(Long reportId, Member member, LabelResult result) {
        return transactionTemplate.execute(status -> {
            String organName = result.organ;
            String categoryName = OrganCategoryMap.getCategory(organName);

            OrganType organType = organTypeRepository
                    .findByMemberAndTypeName(member, categoryName)
                    .orElseGet(() -> {
                        OrganType type = new OrganType();
                        type.setMember(member);
                        type.setTypeName(categoryName);
                        type.setStatus("暂无数据");
                        return organTypeRepository.save(type);
                    });

            OrganProfile profile = organProfileRepository
                    .findByOrganTypeAndOrganName(organType, organName)
                    .orElseGet(() -> {
                        OrganProfile created = new OrganProfile();
                        created.setOrganType(organType);
                        created.setOrganName(organName);
                        created.setReportRefs(new ArrayList<>());
                        return organProfileRepository.save(created);
                    });

            boolean alreadyLinked = false;
            List<OrganReportRef> refs = profile.getReportRefs();
            if (refs == null) {
                refs = new ArrayList<>();
                profile.setReportRefs(refs);
            }

            for (OrganReportRef ref : refs) {
                if (ref.getReport().getId().equals(reportId)) {
                    alreadyLinked = true;
                    break;
                }
            }

            if (!alreadyLinked) {
                Report currentReport = reportRepository.findById(reportId).orElse(null);
                if (currentReport != null) {
                    OrganReportRef ref = new OrganReportRef();
                    ref.setOrganProfile(profile);
                    ref.setReport(currentReport);
                    refs.add(ref);
                    profile = organProfileRepository.save(profile);
                }
            }

            LabelResult merged = new LabelResult();
            merged.organ = organName;
            merged.time = result.time;
            merged.subrep = new JSONObject();

            Map<String, Integer> typeCount = new HashMap<>();
            List<OrganReportRef> latestRefs = profile.getReportRefs();
            if (latestRefs != null) {
                for (OrganReportRef ref : latestRefs) {
                    Report relatedReport = ref.getReport();
                    String relatedJson = relatedReport.getStructuredData();
                    if (relatedJson != null && !relatedJson.isEmpty()) {
                        String type = relatedReport.getReportType();
                        int count = typeCount.getOrDefault(type, 0) + 1;
                        typeCount.put(type, count);
                        String key = count == 1 ? type : type + "_" + count;
                        merged.subrep.put(key, new JSONObject(relatedJson));
                    }
                }
            }

            if (merged.subrep.isEmpty()) {
                logger.warning("器官 [" + organName + "] 没有可用于分析的历史结构化数据，跳过");
                return null;
            }

            OrganAnalysisPreparation preparation = new OrganAnalysisPreparation();
            preparation.organName = organName;
            preparation.organTypeId = organType.getId();
            preparation.profileId = profile.getId();
            preparation.merged = merged;
            return preparation;
        });
    }

    private void saveOrganAnalysis(OrganAnalysisPreparation preparation, JSONObject organAnalysis) {
        transactionTemplate.executeWithoutResult(status -> {
            OrganProfile profile = organProfileRepository.findById(preparation.profileId).orElse(null);
            OrganType organType = organTypeRepository.findById(preparation.organTypeId).orElse(null);
            if (profile == null || organType == null) {
                return;
            }

            profile.setSummary(organAnalysis != null ? organAnalysis.toString() : null);
            profile.setUpdatedAt(LocalDateTime.now());
            organProfileRepository.save(profile);

            if (organAnalysis != null && "暂无数据".equals(organType.getStatus())) {
                organType.setStatus("良好");
                organTypeRepository.save(organType);
            }
        });
    }

    private static class OrganAnalysisPreparation {
        private String organName;
        private Long organTypeId;
        private Long profileId;
        private LabelResult merged;
    }
}
