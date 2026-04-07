package shukangbao.ai;

import okhttp3.OkHttpClient;

@Deprecated
public class Utils {

    public static final OkHttpClient HTTP_CLIENT = shukangbao.ai.common.Utils.HTTP_CLIENT;

    private Utils() {
    }

    public static String scanReportType() {
        return shukangbao.ai.common.Utils.scanReportType();
    }

    public static String asterisks() {
        return shukangbao.ai.common.Utils.asterisks();
    }

    public static String asterisks(int count) {
        return shukangbao.ai.common.Utils.asterisks(count);
    }
}
