package shukangbao.ai.aiprof;

import java.util.HashMap;
import java.util.Map;

/**
 * 器官到各大系统分类的映射字典
 */
public class OrganCategoryMap {

    private static final Map<String, String> ORGAN_TO_SYSTEM_MAP = new HashMap<>();

    static {
        // 头部
        addOrgans("头部", "大脑", "小脑", "脑干", "垂体", "颅骨", "脑膜", "头皮", "头发");

        // 五官
        addOrgans("五官", "眼", "耳", "鼻", "嘴", "嘴唇", "舌", "口腔", "唾液腺", "牙齿", "脸部");

        // 颈部
        addOrgans("颈部", "甲状腺", "甲状旁腺", "咽", "喉", "扁桃体", "颈动脉", "颈静脉", "颈部淋巴结", "颈部皮肤", "颈椎");

        // 胸部
        addOrgans("胸部", "心脏", "肺", "气管", "支气管", "胸腺", "胸骨", "肋骨", "胸膜", "纵隔", "胸背部肌群", "胸背部皮肤", "胸椎", "食管");

        // 腹部
        addOrgans("腹部", "胃", "肝", "胆", "胰", "胰腺", "胰岛", "小肠", "大肠", "阑尾", "脾", "肾", "肾上腺", "输尿管", "膀胱", "尿道", "腹股沟",
                "肛门", "腹主动脉", "下腔静脉", "腰腹部肌群", "腰腹部皮肤", "腰椎", "尾椎", "盆骨");

        // 生殖
        addOrgans("生殖", "睾丸", "附睾", "输精管", "精囊", "前列腺", "阴茎", "卵巢", "输卵管", "胎盘", "子宫", "阴道", "外阴");

        // 四肢
        addOrgans("四肢", "上肢皮肤", "上肢肌群", "肱骨", "桡骨", "尺骨", "腕骨", "掌骨", "指骨", "肩关节", "肘关节", "腕关节", "下肢皮肤", "下肢肌群", "股骨",
                "胫骨", "腓骨", "髌骨", "跗骨", "跖骨", "趾骨", "髋关节", "膝关节", "踝关节");

        // 全身
        addOrgans("全身", "脊髓", "骨骼肌群", "血管", "心血管", "血液", "淋巴", "神经", "躯体", "免疫系统", "肌肉", "骨髓", "心理");
    }

    private static void addOrgans(String typeName, String... organs) {
        for (String organ : organs) {
            ORGAN_TO_SYSTEM_MAP.put(organ, typeName);
        }
    }

    /**
     * 获取器官所属的大类
     * 
     * @param organName 器官名称
     * @return 8大类别之一，如果未找到匹配则默认返回"全身"
     */
    public static String getCategory(String organName) {
        if (organName == null || organName.trim().isEmpty()) {
            return "全身";
        }
        // 如果输入本身就是8大类之一，直接返回
        if (isMajorCategory(organName)) {
            return organName;
        }
        return ORGAN_TO_SYSTEM_MAP.getOrDefault(organName.trim(), "全身");
    }

    /**
     * 判断是否是8大系统类别名称
     */
    public static boolean isMajorCategory(String name) {
        return name.equals("头部") || name.equals("五官") || name.equals("颈部") ||
                name.equals("胸部") || name.equals("腹部") || name.equals("生殖") ||
                name.equals("四肢") || name.equals("全身");
    }

    /**
     * 获所有的8大系统分类名称列表
     */
    public static String[] getAllCategories() {
        return new String[] { "头部", "颈部", "五官", "胸部", "腹部", "生殖", "四肢", "全身" };
    }
}
