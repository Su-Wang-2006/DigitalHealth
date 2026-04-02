package shukangbao.ai.member;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import shukangbao.ai.auth.ApiResponse;
import shukangbao.ai.database.*;
import shukangbao.ai.aiprof.OrganCategoryMap;

import java.util.ArrayList;
import java.util.List;

/**
 * 成员管理接口控制器
 */
@RestController
@RequestMapping("/api/members")
@CrossOrigin(origins = "*")
public class MemberController {

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrganTypeRepository organTypeRepository;

    /**
     * 创建成员
     *
     * POST /api/members/create
     */
    @PostMapping("/create")
    public ResponseEntity<?> createMember(
            @RequestParam("name") String name,
            @RequestParam(value = "birthday", required = false) String birthday,
            @RequestParam(value = "gender", required = false) String gender,
            @RequestParam(value = "avatar", required = false) MultipartFile avatar) {

        try {
            // TODO: 从请求头或Session获取当前用户ID
            // 暂时使用第一个用户（需要完善认证逻辑）
            User user = userRepository.findAll().stream().findFirst().orElse(null);
            if (user == null) {
                return ResponseEntity.badRequest()
                        .body(new CreateMemberResponse(400, "User not found", null));
            }

            Member member = new Member();
            member.setAccount(user);
            member.setName(name);
            member.setBirthDate(birthday);
            member.setGender(gender);
            // TODO: 处理头像上传

            Member saved = memberRepository.save(member);

            // 初始化 8 大系统 (OrganType)
            String[] categories = OrganCategoryMap.getAllCategories();
            for (String category : categories) {
                OrganType ot = new OrganType();
                ot.setMember(saved);
                ot.setTypeName(category);
                ot.setStatus("暂无数据");
                organTypeRepository.save(ot);
            }

            MemberItem item = toMemberItem(saved);
            return ResponseEntity.ok(new CreateMemberResponse(200, "Success", item));

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new CreateMemberResponse(500, "Failed: " + e.getMessage(), null));
        }
    }

    /**
     * 获取主成员（默认成员）
     *
     * GET /api/members/primary
     */
    @GetMapping("/primary")
    public ResponseEntity<?> getPrimaryMember() {
        try {
            // TODO: 根据当前登录用户获取
            User user = userRepository.findAll().stream().findFirst().orElse(null);
            if (user == null) {
                return ResponseEntity.ok(new PrimaryMemberResponse(200, "No user", null));
            }

            List<Member> members = memberRepository.findByAccountId(user.getId());
            if (members.isEmpty()) {
                return ResponseEntity.ok(new PrimaryMemberResponse(200, "No member", null));
            }

            // 返回第一个成员作为主成员
            MemberItem item = toMemberItem(members.get(0));
            return ResponseEntity.ok(new PrimaryMemberResponse(200, "Success", item));

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new PrimaryMemberResponse(500, "Failed: " + e.getMessage(), null));
        }
    }

    /**
     * 获取成员列表
     *
     * GET /api/members/list
     */
    @GetMapping("/list")
    public ResponseEntity<?> getMemberList() {
        try {
            // TODO: 根据当前登录用户获取
            User user = userRepository.findAll().stream().findFirst().orElse(null);
            if (user == null) {
                return ResponseEntity.ok(new MemberListResponse(200, "No user", new ArrayList<>()));
            }

            List<Member> members = memberRepository.findByAccountId(user.getId());
            List<MemberItem> items = new ArrayList<>();
            for (Member m : members) {
                items.add(toMemberItem(m));
            }

            return ResponseEntity.ok(new MemberListResponse(200, "Success", items));

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new MemberListResponse(500, "Failed: " + e.getMessage(), null));
        }
    }

    // ============ 辅助方法 ============

    private MemberItem toMemberItem(Member m) {
        MemberItem item = new MemberItem();
        item.setId(m.getId());
        item.setName(m.getName());
        item.setBirthday(m.getBirthDate());
        item.setGender(m.getGender());
        item.setAvatarUrl(null); // TODO: 头像URL
        return item;
    }

    // ============ 响应 DTO 内部类 ============

    public static class MemberItem {
        private Long id;
        private String name;
        private String birthday;
        private String gender;
        private String avatarUrl;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getBirthday() {
            return birthday;
        }

        public void setBirthday(String birthday) {
            this.birthday = birthday;
        }

        public String getGender() {
            return gender;
        }

        public void setGender(String gender) {
            this.gender = gender;
        }

        public String getAvatarUrl() {
            return avatarUrl;
        }

        public void setAvatarUrl(String avatarUrl) {
            this.avatarUrl = avatarUrl;
        }
    }

    public static class CreateMemberResponse {
        private int code;
        private String msg;
        private MemberItem data;

        public CreateMemberResponse(int code, String msg, MemberItem data) {
            this.code = code;
            this.msg = msg;
            this.data = data;
        }

        public int getCode() {
            return code;
        }

        public String getMsg() {
            return msg;
        }

        public MemberItem getData() {
            return data;
        }
    }

    public static class PrimaryMemberResponse {
        private int code;
        private String msg;
        private MemberItem data;

        public PrimaryMemberResponse(int code, String msg, MemberItem data) {
            this.code = code;
            this.msg = msg;
            this.data = data;
        }

        public int getCode() {
            return code;
        }

        public String getMsg() {
            return msg;
        }

        public MemberItem getData() {
            return data;
        }
    }

    public static class MemberListResponse {
        private int code;
        private String msg;
        private List<MemberItem> data;

        public MemberListResponse(int code, String msg, List<MemberItem> data) {
            this.code = code;
            this.msg = msg;
            this.data = data;
        }

        public int getCode() {
            return code;
        }

        public String getMsg() {
            return msg;
        }

        public List<MemberItem> getData() {
            return data;
        }
    }
}