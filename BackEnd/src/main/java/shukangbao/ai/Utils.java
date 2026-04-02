package shukangbao.ai;

import java.util.Scanner;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;

public class Utils {
	// 整个AI功能只使用一个HTTP_CLIENT	
    public static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(280, TimeUnit.SECONDS)
            .readTimeout(280, TimeUnit.SECONDS)
            .writeTimeout(280, TimeUnit.SECONDS)
            .callTimeout(280, TimeUnit.SECONDS)
            .build();

	public static String scanReportType() {
		Scanner scanner = new Scanner(System.in);
		StringBuilder sb = new StringBuilder("请选择报告类型编号：");
		for (int i = 0; i < ReportType.reportTypeList.length; i++) {
			sb.append("(" + i + ")" + ReportType.reportTypeList[i] + "、");
		}
		sb.deleteCharAt(sb.length() - 1);
		System.out.println(sb.toString());

		int reportTypeId = scanner.nextInt();
		String reportType = ReportType.reportTypeList[reportTypeId];
		scanner.close();
		return reportType;
	}

	public static String asterisks() {
		return asterisks(200);
	}

	public static String asterisks(int n) {
		StringBuffer sb = new StringBuffer();
		for (int i = 0; i < n; i++)
			sb.append("*");
		return sb.toString();
	}

	public static void main(String[] args) {
		while (true) {
			String rt = Utils.scanReportType();
			System.out.println(rt);
		}

	}
}
