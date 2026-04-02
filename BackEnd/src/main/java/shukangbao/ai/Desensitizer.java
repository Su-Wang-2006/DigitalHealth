package shukangbao.ai;

import java.util.regex.Pattern;

/**
 * 敏感信息脱敏工具类
 * 
 * 支持：姓名、身份证、手机号、病历号等医疗敏感信息的脱敏处理
 */
public class Desensitizer {

    // 正则匹配模式
    private static final Pattern PHONE_PATTERN = Pattern.compile("1[3-9]\\d{9}");
    private static final Pattern ID_CARD_PATTERN = Pattern.compile("\\d{17}[\\dXx]");

    /**
     * 姓名脱敏：保留姓，名用*代替
     * 张三 → 张*
     * 欧阳娜娜 → 欧阳**
     */
    public static String maskName(String name) {
        if (name == null || name.isEmpty())
            return name;
        if (name.length() == 1)
            return "*";
        if (name.length() == 2)
            return name.charAt(0) + "*";

        // 处理复姓
        String[] compoundSurnames = { "欧阳", "上官", "司马", "诸葛", "东方", "皇甫" };
        for (String surname : compoundSurnames) {
            if (name.startsWith(surname)) {
                return surname + "*".repeat(name.length() - 2);
            }
        }
        return name.charAt(0) + "*".repeat(name.length() - 1);
    }

    /**
     * 手机号脱敏：保留前3后4
     * 13812345678 → 138****5678
     */
    public static String maskPhone(String phone) {
        if (phone == null || phone.length() != 11)
            return phone;
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }

    /**
     * 身份证脱敏：保留前6后4
     * 310101199001011234 → 310101********1234
     */
    public static String maskIdCard(String idCard) {
        if (idCard == null || idCard.length() != 18)
            return idCard;
        return idCard.substring(0, 6) + "********" + idCard.substring(14);
    }

    /**
     * 病历号脱敏：保留前2后2
     * 2024001234 → 20****34
     */
    public static String maskMedicalId(String medicalId) {
        if (medicalId == null || medicalId.length() < 5)
            return medicalId;
        int len = medicalId.length();
        return medicalId.substring(0, 2) + "*".repeat(len - 4) + medicalId.substring(len - 2);
    }

    /**
     * 地址脱敏：只保留省市，隐藏详细地址
     * 上海市浦东新区张江高科技园区XX路XX号 → 上海市浦东新区****
     */
    public static String maskAddress(String address) {
        if (address == null || address.isEmpty())
            return address;
        // 简单处理：找到"区"或"县"后截断
        int idx = Math.max(address.indexOf("区"), address.indexOf("县"));
        if (idx > 0 && idx < address.length() - 1) {
            return address.substring(0, idx + 1) + "****";
        }
        // 找不到就保留前6个字符
        return address.length() > 6 ? address.substring(0, 6) + "****" : address;
    }

    // 匹配JSON中的姓名字段: "姓名": "张三" 或 "姓名":"张三"
    private static final Pattern NAME_FIELD_PATTERN = Pattern.compile(
            "(\"(?:姓名|患者姓名|儿童姓名|患者|病人姓名|婴儿姓名|新生儿姓名)\"\\s*:\\s*\")([^\"]{1,10})(\")");

    /**
     * 自动检测并脱敏文本中的敏感信息
     * 支持：手机号、身份证、JSON中的姓名字段
     */
    public static String autoMask(String text) {
        if (text == null)
            return null;

        // 脱敏手机号
        text = PHONE_PATTERN.matcher(text).replaceAll(match -> maskPhone(match.group()));

        // 脱敏身份证
        text = ID_CARD_PATTERN.matcher(text).replaceAll(match -> maskIdCard(match.group()));

        // 脱敏JSON中的姓名字段
        text = NAME_FIELD_PATTERN.matcher(text).replaceAll(match -> {
            String prefix = match.group(1); // "姓名": "
            String name = match.group(2); // 张三
            String suffix = match.group(3); // "
            return prefix + maskName(name) + suffix;
        });

        return text;
    }

    // 测试
    public static void main(String[] args) {
        System.out.println("姓名脱敏: " + maskName("张三")); // 张*
        System.out.println("姓名脱敏: " + maskName("欧阳娜娜")); // 欧阳**
        System.out.println("手机脱敏: " + maskPhone("13812345678")); // 138****5678
        System.out.println("身份证脱敏: " + maskIdCard("310101199001011234")); // 310101********1234
        System.out.println("病历号脱敏: " + maskMedicalId("2024001234")); // 20****34
        System.out.println("地址脱敏: " + maskAddress("上海市浦东新区张江高科XX路")); // 上海市浦东新区****

        String report = "患者张三，手机13812345678，身份证310101199001011234";
        System.out.println("自动脱敏: " + autoMask(report));
    }
}
