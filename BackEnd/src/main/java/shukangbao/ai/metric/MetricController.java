package shukangbao.ai.metric;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import shukangbao.ai.auth.ApiResponse;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/metrics")
public class MetricController {

    @Autowired
    private MetricService metricService;

    @GetMapping
    public ResponseEntity<?> getMemberMetrics(
            @RequestParam("memberId") Long memberId,
            @RequestParam(value = "limit", defaultValue = "2") int limit
    ) {
        try {
            List<MetricService.MetricGroupDTO> groups = metricService.getLatestMetricsByMember(memberId, limit);
            Map<String, Object> data = new HashMap<>();
            data.put("items", groups);
            return ResponseEntity.ok(ApiResponse.success("OK", data));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error(500, "metrics failed: " + e.getMessage()));
        }
    }
}
