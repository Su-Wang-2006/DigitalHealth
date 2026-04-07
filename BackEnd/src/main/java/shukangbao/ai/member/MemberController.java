package shukangbao.ai.member;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import shukangbao.ai.auth.AuthConstants;
import shukangbao.ai.auth.ForbiddenException;
import shukangbao.ai.database.Member;
import shukangbao.ai.database.MemberRepository;
import shukangbao.ai.database.User;
import shukangbao.ai.database.UserRepository;
import shukangbao.ai.storage.FileStorageService;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/members")
public class MemberController {

    private static final List<DateTimeFormatter> BIRTHDAY_FORMATTERS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("yyyy\u5e74MM\u6708dd\u65e5")
    );
    private static final Set<String> ALLOWED_GENDERS = Set.of("\u7537\u751f", "\u5973\u751f");

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FileStorageService fileStorageService;

    @PostMapping("/create")
    public ResponseEntity<?> createMember(
            @RequestAttribute(AuthConstants.CURRENT_USER_ID_ATTR) Long currentUserId,
            @RequestParam("name") String name,
            @RequestParam(value = "birthday", required = false) String birthday,
            @RequestParam(value = "gender", required = false) String gender,
            @RequestParam(value = "avatar", required = false) MultipartFile avatar) {

        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ForbiddenException("User not found"));

        Member member = new Member();
        member.setAccount(user);
        member.setName(validateName(name));
        member.setBirthDate(parseBirthday(birthday));
        member.setGender(validateGender(gender));
        Member saved = memberRepository.save(member);

        if (avatar != null && !avatar.isEmpty()) {
            try {
                String avatarPath = fileStorageService.storeAvatar(avatar, currentUserId, saved.getId());
                saved.setAvatarPath(avatarPath);
                saved = memberRepository.save(saved);
            } catch (IOException ioException) {
                throw new IllegalArgumentException("Avatar save failed", ioException);
            }
        }

        return ResponseEntity.ok(new CreateMemberResponse(200, "Success", toMemberItem(saved)));
    }

    @GetMapping("/primary")
    public ResponseEntity<?> getPrimaryMember(
            @RequestAttribute(AuthConstants.CURRENT_USER_ID_ATTR) Long currentUserId) {
        List<Member> members = memberRepository.findByAccountId(currentUserId);
        if (members.isEmpty()) {
            return ResponseEntity.ok(new PrimaryMemberResponse(200, "No member", null));
        }
        return ResponseEntity.ok(new PrimaryMemberResponse(200, "Success", toMemberItem(members.get(0))));
    }

    @GetMapping("/list")
    public ResponseEntity<?> getMemberList(
            @RequestAttribute(AuthConstants.CURRENT_USER_ID_ATTR) Long currentUserId) {
        List<Member> members = memberRepository.findByAccountId(currentUserId);
        List<MemberItem> items = new ArrayList<>();
        for (Member member : members) {
            items.add(toMemberItem(member));
        }
        return ResponseEntity.ok(new MemberListResponse(200, "Success", items));
    }

    private MemberItem toMemberItem(Member member) {
        MemberItem item = new MemberItem();
        item.setId(member.getId());
        item.setName(member.getName());
        item.setBirthday(formatBirthday(member.getBirthDate()));
        item.setGender(member.getGender());
        item.setAvatarUrl(toPublicStoragePath(member.getAvatarPath()));
        return item;
    }

    private String toPublicStoragePath(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return null;
        }
        String normalized = relativePath.replace("\\", "/");
        return normalized.startsWith("/storage/") ? normalized : "/storage/" + normalized;
    }

    private String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }
        String normalized = name.trim();
        if (normalized.length() > 50) {
            throw new IllegalArgumentException("Name is too long");
        }
        return normalized;
    }

    private String validateGender(String gender) {
        if (gender == null || gender.isBlank()) {
            return null;
        }
        String normalized = gender.trim();
        if (!ALLOWED_GENDERS.contains(normalized)) {
            throw new IllegalArgumentException("Invalid gender");
        }
        return normalized;
    }

    private LocalDate parseBirthday(String birthday) {
        if (birthday == null || birthday.isBlank()) {
            return null;
        }
        String normalized = birthday.trim();
        for (DateTimeFormatter formatter : BIRTHDAY_FORMATTERS) {
            try {
                return LocalDate.parse(normalized, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        throw new IllegalArgumentException("Invalid birthday");
    }

    private String formatBirthday(LocalDate birthday) {
        return birthday == null ? null : DateTimeFormatter.ISO_LOCAL_DATE.format(birthday);
    }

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
        private final int code;
        private final String msg;
        private final MemberItem data;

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
        private final int code;
        private final String msg;
        private final MemberItem data;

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
        private final int code;
        private final String msg;
        private final List<MemberItem> data;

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
