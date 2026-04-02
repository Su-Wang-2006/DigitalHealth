package shukangbao.ai.aiprof;

/**
 * aiprof模块配置
 * 
 * 用于切换数据来源模式：
 * - MODE_MEMORY (1): 从Kimi内存直接取数据（实时处理）
 * - MODE_DATABASE (2): 从数据库反查数据（解耦处理）
 */
public class AiprofConfig {

    /** 模式1：从内存直接处理（Kimi返回后立即分析） */
    public static final int MODE_MEMORY = 1;

    /** 模式2：从数据库读取（先存库再分析） */
    public static final int MODE_DATABASE = 2;

    /** 当前处理模式（默认为内存模式） */
    private static int currentMode = MODE_MEMORY;

    /**
     * 获取当前处理模式
     */
    public static int getMode() {
        return currentMode;
    }

    /**
     * 设置处理模式
     * 
     * @param mode 1=内存模式, 2=数据库模式
     */
    public static void setMode(int mode) {
        if (mode == MODE_MEMORY || mode == MODE_DATABASE) {
            currentMode = mode;
        } else {
            throw new IllegalArgumentException("Invalid mode: " + mode + ". Use 1 (MEMORY) or 2 (DATABASE).");
        }
    }

    /**
     * 是否为内存模式
     */
    public static boolean isMemoryMode() {
        return currentMode == MODE_MEMORY;
    }

    /**
     * 是否为数据库模式
     */
    public static boolean isDatabaseMode() {
        return currentMode == MODE_DATABASE;
    }

    /**
     * 获取模式名称
     */
    public static String getModeName() {
        return currentMode == MODE_MEMORY ? "MEMORY" : "DATABASE";
    }
}
