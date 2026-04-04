package shukangbao.ai.metric;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import shukangbao.ai.auth.ApiResponse;
import shukangbao.ai.auth.AuthConstants;
import shukangbao.ai.auth.ForbiddenException;
import shukangbao.ai.database.MemberRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/metrics")
public class MetricController {

    @Autowired
    private MetricService metricService;

    @Autowired
    private MemberRepository memberRepository;

    @GetMapping
    public ResponseEntity<?> getMemberMetrics(
            @RequestAttribute(AuthConstants.CURRENT_USER_ID_ATTR) Long currentUserId,
            @RequestParam("memberId") Long memberId,
            @RequestParam(value = "limit", defaultValue = "2") int limit
    ) {
        memberRepository.findByIdAndAccountId(memberId, currentUserId)
                .orElseThrow(() -> new ForbiddenException("Member not found"));

        List<MetricService.MetricGroupDTO> groups = metricService.getLatestMetricsByMember(memberId, limit);
        Map<String, Object> data = new HashMap<>();
        data.put("items", groups);
        return ResponseEntity.ok(ApiResponse.success("OK", data));
    }
}
