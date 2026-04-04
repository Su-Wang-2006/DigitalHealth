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
import shukangbao.ai.auth.AuthConstants;
import shukangbao.ai.auth.ForbiddenException;
import shukangbao.ai.database.Member;
import shukangbao.ai.database.MemberRepository;
import shukangbao.ai.database.OrganProfile;
import shukangbao.ai.database.OrganType;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/health")
public class HealthPortraitController {

    @Autowired
    private MemberRepository memberRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional(readOnly = true)
    @GetMapping("/portrait/{memberId}")
    public ResponseEntity<HealthPortraitDTO> getPortrait(
            @RequestAttribute(AuthConstants.CURRENT_USER_ID_ATTR) Long currentUserId,
            @PathVariable Long memberId) {
        Member member = memberRepository.findByIdAndAccountId(memberId, currentUserId)
                .orElseThrow(() -> new ForbiddenException("Member not found"));

        HealthPortraitDTO root = new HealthPortraitDTO();
        List<HealthPortraitDTO.CategoryDTO> categories = new ArrayList<>();

        if (member.getOrganTypes() != null) {
            for (OrganType type : member.getOrganTypes()) {
                HealthPortraitDTO.CategoryDTO catDTO = new HealthPortraitDTO.CategoryDTO();
                catDTO.setTypeName(type.getTypeName());
                catDTO.setStatus(type.getStatus());

                List<Object> findingsList = new ArrayList<>();
                if (type.getOrganProfiles() != null) {
                    for (OrganProfile profile : type.getOrganProfiles()) {
                        String rawSummary = profile.getSummary();
                        if (rawSummary == null) {
                            continue;
                        }
                        try {
                            findingsList.add(objectMapper.readValue(rawSummary, Object.class));
                        } catch (Exception exception) {
                            findingsList.add(rawSummary);
                        }
                    }
                }

                catDTO.setFindings(findingsList);
                categories.add(catDTO);
            }
        }

        root.setCategories(categories);
        return ResponseEntity.ok(root);
    }
}
