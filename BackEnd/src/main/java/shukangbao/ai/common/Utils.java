package shukangbao.ai.common;

import okhttp3.OkHttpClient;

import java.util.Scanner;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public class Utils {

    private static final Logger LOGGER = Logger.getLogger(Utils.class.getName());

    public static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(280, TimeUnit.SECONDS)
            .readTimeout(280, TimeUnit.SECONDS)
            .writeTimeout(280, TimeUnit.SECONDS)
            .callTimeout(280, TimeUnit.SECONDS)
            .build();

    protected Utils() {
    }

    public static String scanReportType() {
        Scanner scanner = new Scanner(System.in);
        StringBuilder builder = new StringBuilder("请输入报告类型编号: ");
        for (int index = 0; index < ReportType.reportTypeList.length; index++) {
            builder.append("(").append(index).append(")").append(ReportType.reportTypeList[index]).append("、");
        }
        builder.deleteCharAt(builder.length() - 1);
        LOGGER.info(builder::toString);

        int reportTypeId = scanner.nextInt();
        String reportType = ReportType.reportTypeList[reportTypeId];
        scanner.close();
        return reportType;
    }

    public static String asterisks() {
        return asterisks(200);
    }

    public static String asterisks(int count) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < count; i++) {
            builder.append("*");
        }
        return builder.toString();
    }

    public static void main(String[] args) {
        while (true) {
            String reportType = Utils.scanReportType();
            LOGGER.info(reportType);
        }
    }
}
