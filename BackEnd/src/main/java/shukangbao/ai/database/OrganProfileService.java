package shukangbao.ai.database;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import shukangbao.ai.aiprof.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.logging.Logger;

/**
 * 器官画像服务
 *
 * 负责管理 organ_profiles 表和 organ_report_refs 表。
 * 核心逻辑：上传新报告后，对每个涉及的器官，聚合该成员所有相关报告的数据，
 * 调用 AI 生成器官级别的健康综述，并 UPSERT 到 organ_profiles 表。
 */
@Service
public class OrganProfileService {

    private static final Logger logger = Logger.getLogger(OrganProfileService.class.getName());

    @Autowired
    private OrganProfileRepository organProfileRepository;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private OrganTypeRepository organTypeRepository;

    /**
     * 处理新报告的器官画像更新
     *
     * 1. 对当前报告进行器官打标
     * 2. 将打标结果存入 organ_report_refs
     * 3. 对每个器官，拉取该成员所有相关报告数据
     * 4. 聚合后调用 HealthAnalyzer 生成综述
     * 5. UPSERT 器官画像
     *
     * @param reportId       当前报告ID
     * @param structuredJson 当前报告的结构化JSON
     * @param reportType     报告类型
     */
    @Transactional
    public void updateOrganProfiles(Long reportId, String structuredJson, String reportType) {
        logger.info("[OrganProfileService] 开始更新器官画像, reportId=" + reportId);

        try {
            // 获取报告和成员信息
            Report report = reportRepository.findById(reportId).orElse(null);
            if (report == null) {
                logger.severe("报告不存在: " + reportId);
                return;
            }
            Member member = report.getMember();

            // 器官打标（复用现有的 OrganLabel）
            JSONObject jsonData = new JSONObject(structuredJson);
            List<LabelResult> organResults = OrganLabel.classify(jsonData, reportType);
            logger.info("识别到 " + organResults.size() + " 个器官");

            if (organResults.isEmpty()) {
                logger.warning("未识别到任何器官，跳过画像更新");
                return;
            }

            // 对每个器官，关联报告并聚合分析
            for (LabelResult result : organResults) {
                String organName = result.organ;

                // 确定器官所属的大类
                String categoryName = OrganCategoryMap.getCategory(organName);

                // 查找或创建该成员大类 (理论上建档时会初始化，以防万一这里兜底创建)
                OrganType organType = organTypeRepository
                        .findByMemberAndTypeName(member, categoryName)
                        .orElse(null);

                if (organType == null) {
                    organType = new OrganType();
                    organType.setMember(member);
                    organType.setTypeName(categoryName);
                    organType.setStatus("暂无数据");
                    organType = organTypeRepository.save(organType);
                }

                // 查找或创建该大类下的器官画像
                OrganProfile profile = organProfileRepository
                        .findByOrganTypeAndOrganName(organType, organName)
                        .orElse(null);

                if (profile == null) {
                    profile = new OrganProfile();
                    profile.setOrganType(organType);
                    profile.setOrganName(organName);
                    profile.setReportRefs(new ArrayList<>());
                    profile = organProfileRepository.save(profile);
                }

                // 检查当前报告是否已关联到该器官（避免重复）
                boolean alreadyLinked = false;
                if (profile.getReportRefs() != null) {
                    for (OrganReportRef ref : profile.getReportRefs()) {
                        if (ref.getReport().getId().equals(reportId)) {
                            alreadyLinked = true;
                            break;
                        }
                    }
                }
                if (!alreadyLinked) {
                    OrganReportRef ref = new OrganReportRef();
                    ref.setOrganProfile(profile);
                    ref.setReport(report);
                    profile.getReportRefs().add(ref);
                }

                // 聚合所有相关报告的 subrep 到一个 LabelResult 中
                LabelResult merged = new LabelResult();
                merged.organ = organName;
                merged.time = result.time;
                merged.subrep = new JSONObject();

                Map<String, Integer> typeCount = new HashMap<>();
                for (OrganReportRef ref : profile.getReportRefs()) {
                    Report relatedReport = ref.getReport();
                    String relatedJson = relatedReport.getStructuredData();
                    if (relatedJson != null && !relatedJson.isEmpty()) {
                        // 同类型报告加序号区分，如 "检验报告", "检验报告_2"
                        String type = relatedReport.getReportType();
                        int count = typeCount.getOrDefault(type, 0) + 1;
                        typeCount.put(type, count);
                        String key = count == 1 ? type : type + "_" + count;
                        merged.subrep.put(key, new JSONObject(relatedJson));
                    }
                }

                // 调用 HealthAnalyzer 生成综述（一次性传入所有报告数据）
                int reportCount = merged.subrep.length();
                logger.info("正在为器官 [" + organName + "] 聚合 " + reportCount + " 份报告进行分析...");
                List<LabelResult> singleList = new ArrayList<>();
                singleList.add(merged);
                JSONObject organAnalysis = HealthAnalyzer.analysis(singleList);

                // 更新器官画像
                profile.setSummary(organAnalysis != null ? organAnalysis.toString() : null);
                profile.setUpdatedAt(LocalDateTime.now());
                organProfileRepository.save(profile);
                logger.info("器官 [" + organName + "] 画像更新完成");

                // 状态向上冒泡更新到大类
                // 暂时简单实现：如果有新数据，且之前是暂无数据，则变更为良好（或其他基于AI分析的逻辑）
                if (organAnalysis != null) {
                    // TODO: 这里可以根据 AI 给出的具体异常标识来判断是否应该是“健康提醒”
                    // 默认如果有分析结果，我们将大类状态变为“良好”，如果有异常则变为“健康提醒”
                    String currentStatus = organType.getStatus();
                    if ("暂无数据".equals(currentStatus)) {
                        organType.setStatus("良好"); // 默认有数据即为良好
                    }
                    // 暂时这里先固定有分析结果就标识为良好，如果需要根据JSON内容判定，可进行扩展解析
                    // update status
                    organTypeRepository.save(organType);
                }
            }

            logger.info("[OrganProfileService] 器官画像更新完成");

        } catch (Exception e) {
            logger.severe("器官画像更新失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}