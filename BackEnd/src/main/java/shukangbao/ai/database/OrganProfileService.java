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
        logger.info("[OrganProfileService] start update, reportId=" + reportId);

        Report report = reportRepository.findById(reportId).orElse(null);
        if (report == null) {
            logger.severe("Report not found: " + reportId);
            return;
        }

        Member member = report.getMember();
        JSONObject jsonData = new JSONObject(structuredJson);
        List<LabelResult> organResults = OrganLabel.classify(jsonData, reportType);
        logger.info("Recognized organ count: " + organResults.size());

        if (organResults.isEmpty()) {
            logger.warning("No organ labels were produced for reportId=" + reportId);
            return;
        }

        for (LabelResult result : organResults) {
            try {
                OrganAnalysisPreparation preparation = prepareOrganAnalysis(reportId, member, result);
                if (preparation == null) {
                    continue;
                }

                int reportCount = preparation.merged.subrep.length();
                logger.info("Analyzing organ [" + preparation.organName + "] with " + reportCount + " related reports");

                List<LabelResult> singleList = new ArrayList<>();
                singleList.add(preparation.merged);
                JSONObject organAnalysis = HealthAnalyzer.analysis(singleList);

                saveOrganAnalysis(preparation, organAnalysis);
                logger.info("Organ [" + preparation.organName + "] portrait updated");
            } catch (Exception exception) {
                logger.severe("Organ [" + result.organ + "] portrait update failed: " + exception.getMessage());
                throw exception;
            }
        }

        logger.info("[OrganProfileService] update finished");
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
                        type.setStatus(OrganType.STATUS_NO_DATA);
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
                logger.warning("No structured history for organ [" + organName + "], skip");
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

            if (organAnalysis != null && OrganType.STATUS_NO_DATA.equals(organType.getStatus())) {
                organType.setStatus(OrganType.STATUS_GOOD);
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
