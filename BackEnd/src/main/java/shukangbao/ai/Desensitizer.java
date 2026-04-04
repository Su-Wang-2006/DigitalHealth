package shukangbao.ai;

import java.util.regex.Pattern;
import java.util.logging.Logger;

/**
 * 敏感信息脱敏工具类。
 */
public class Desensitizer {

    private static final Logger LOGGER = Logger.getLogger(Desensitizer.class.getName());

    private static final Pattern PHONE_PATTERN = Pattern.compile("1[3-9]\\d{9}");
    private static final Pattern ID_CARD_PATTERN = Pattern.compile("\\d{17}[\\dXx]");
    private static final Pattern NAME_FIELD_PATTERN = Pattern.compile(
            "(\"(?:姓名|患者姓名|儿童姓名|患者|病人姓名|婴儿姓名|新生儿姓名)\"\\s*:\\s*\")([^\"]{1,10})(\")");

    private Desensitizer() {
    }

    /**
     * 姓名脱敏：保留姓，名字用 * 替代。
     */
    public static String maskName(String name) {
        if (name == null || name.isEmpty()) {
            return name;
        }
        if (name.length() == 1) {
            return "*";
        }
        if (name.length() == 2) {
            return name.charAt(0) + "*";
        }

        String[] compoundSurnames = {"欧阳", "上官", "司马", "诸葛", "东方", "皇甫"};
        for (String surname : compoundSurnames) {
            if (name.startsWith(surname)) {
                return surname + "*".repeat(name.length() - surname.length());
            }
        }
        return name.charAt(0) + "*".repeat(name.length() - 1);
    }

    /**
     * 手机号脱敏：保留前三后四位。
     */
    public static String maskPhone(String phone) {
        if (phone == null || phone.length() != 11) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }

    /**
     * 身份证脱敏：保留前六后四位。
     */
    public static String maskIdCard(String idCard) {
        if (idCard == null || idCard.length() != 18) {
            return idCard;
        }
        return idCard.substring(0, 6) + "********" + idCard.substring(14);
    }

    /**
     * 病历号脱敏：保留前两后两位。
     */
    public static String maskMedicalId(String medicalId) {
        if (medicalId == null || medicalId.length() < 5) {
            return medicalId;
        }
        int len = medicalId.length();
        return medicalId.substring(0, 2) + "*".repeat(len - 4) + medicalId.substring(len - 2);
    }

    /**
     * 地址脱敏：只保留省市区等前缀。
     */
    public static String maskAddress(String address) {
        if (address == null || address.isEmpty()) {
            return address;
        }
        int districtIndex = Math.max(address.indexOf("区"), address.indexOf("县"));
        if (districtIndex > 0 && districtIndex < address.length() - 1) {
            return address.substring(0, districtIndex + 1) + "****";
        }
        return address.length() > 6 ? address.substring(0, 6) + "****" : address;
    }

    /**
     * 自动识别并脱敏文本中的手机号、身份证号和 JSON 姓名字段。
     */
    public static String autoMask(String text) {
        if (text == null) {
            return null;
        }

        text = PHONE_PATTERN.matcher(text).replaceAll(match -> maskPhone(match.group()));
        text = ID_CARD_PATTERN.matcher(text).replaceAll(match -> maskIdCard(match.group()));
        text = NAME_FIELD_PATTERN.matcher(text).replaceAll(match -> {
            String prefix = match.group(1);
            String name = match.group(2);
            String suffix = match.group(3);
            return prefix + maskName(name) + suffix;
        });

        return text;
    }

    public static void main(String[] args) {
        String report = "患者张三，手机13812345678，身份证310101199001011234";
        LOGGER.info("自动脱敏示例: " + autoMask(report));
    }
}
