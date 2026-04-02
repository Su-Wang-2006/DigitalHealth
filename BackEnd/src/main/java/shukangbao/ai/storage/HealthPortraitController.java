package shukangbao.ai.storage;

import com.fasterxml.jackson.databind.ObjectMapper; // 必须导入
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import shukangbao.ai.database.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/health")
public class HealthPortraitController {

    @Autowired
    private MemberRepository memberRepository;

    // Spring 默认自带的 JSON 解析器
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional(readOnly = true)
    @GetMapping("/portrait/{memberId}")
    public ResponseEntity<HealthPortraitDTO> getPortrait(@PathVariable Long memberId) {
        Member member = memberRepository.findById(memberId).orElse(null);
        if (member == null) return ResponseEntity.notFound().build();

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
                        if (rawSummary != null) {
                            try {
                                // 【关键操作】：将 String 转为 Object，Jackson 序列化时就不会加斜杠
                                Object jsonNode = objectMapper.readValue(rawSummary, Object.class);
                                findingsList.add(jsonNode);
                            } catch (Exception e) {
                                // 如果解析失败，兜底存入原始字符串
                                findingsList.add(rawSummary);
                            }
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