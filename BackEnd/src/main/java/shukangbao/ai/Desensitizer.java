package shukangbao.ai;

@Deprecated
public class Desensitizer {

    private Desensitizer() {
    }

    public static String maskName(String name) {
        return shukangbao.ai.common.Desensitizer.maskName(name);
    }

    public static String maskPhone(String phone) {
        return shukangbao.ai.common.Desensitizer.maskPhone(phone);
    }

    public static String maskIdCard(String idCard) {
        return shukangbao.ai.common.Desensitizer.maskIdCard(idCard);
    }

    public static String maskMedicalId(String medicalId) {
        return shukangbao.ai.common.Desensitizer.maskMedicalId(medicalId);
    }

    public static String maskAddress(String address) {
        return shukangbao.ai.common.Desensitizer.maskAddress(address);
    }

    public static String autoMask(String text) {
        return shukangbao.ai.common.Desensitizer.autoMask(text);
    }
}
