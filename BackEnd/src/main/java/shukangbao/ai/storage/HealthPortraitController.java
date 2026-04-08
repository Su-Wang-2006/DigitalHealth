package shukangbao.ai.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import shukangbao.ai.aiprof.OrganCategoryMap;
import shukangbao.ai.auth.AuthConstants;
import shukangbao.ai.auth.ForbiddenException;
import shukangbao.ai.database.Member;
import shukangbao.ai.database.MemberRepository;
import shukangbao.ai.database.OrganProfile;
import shukangbao.ai.database.OrganType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthPortraitController {

    @Autowired
    private MemberRepository memberRepository;

    private final ObjectMapper objectMapper;

    public HealthPortraitController(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    @GetMapping("/portrait/{memberId}")
    public ResponseEntity<HealthPortraitDTO> getPortrait(
            @RequestAttribute(AuthConstants.CURRENT_USER_ID_ATTR) Long currentUserId,
            @PathVariable Long memberId) {
        Member member = memberRepository.findByIdAndAccountId(memberId, currentUserId)
                .orElseThrow(() -> new ForbiddenException("Member not found"));

        HealthPortraitDTO root = new HealthPortraitDTO();
        List<HealthPortraitDTO.CategoryDTO> categories = new ArrayList<>();
        Map<String, OrganType> existingTypes = new LinkedHashMap<>();

        if (member.getOrganTypes() != null) {
            for (OrganType type : member.getOrganTypes()) {
                existingTypes.put(type.getTypeName(), type);
            }
        }

        for (String categoryName : OrganCategoryMap.getAllCategories()) {
            OrganType type = existingTypes.get(categoryName);
            HealthPortraitDTO.CategoryDTO catDTO = new HealthPortraitDTO.CategoryDTO();
            catDTO.setTypeName(categoryName);
            catDTO.setStatus(type == null || type.getStatus() == null || type.getStatus().isBlank()
                    ? OrganType.STATUS_NO_DATA
                    : type.getStatus());

            List<Map<String, Object>> findingsList = new ArrayList<>();
            if (type != null && type.getOrganProfiles() != null) {
                for (OrganProfile profile : type.getOrganProfiles()) {
                    String rawSummary = profile.getSummary();
                    if (rawSummary == null) {
                        continue;
                    }
                    try {
                        Map<String, Object> parsed = objectMapper.readValue(rawSummary, Map.class);
                        Object organData = parsed.get(profile.getOrganName());
                        if (organData instanceof Map<?, ?> organMap) {
                            ((Map<String, Object>) organMap).put(
                                    "updatedAt",
                                    profile.getUpdatedAt() != null ? profile.getUpdatedAt().toString() : null
                            );
                        }
                        findingsList.add(parsed);
                    } catch (Exception exception) {
                        // Keep the response shape stable for the frontend by skipping invalid summaries.
                    }
                }
            }

            catDTO.setFindings(findingsList);
            categories.add(catDTO);
        }

        root.setCategories(categories);
        return ResponseEntity.ok(root);
    }
}
