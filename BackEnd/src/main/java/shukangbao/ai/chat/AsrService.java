package shukangbao.ai.chat;

import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.util.Base64;
import java.util.logging.Logger;

/**
 * 百度语音识别 ASR
 */
public class AsrService {

    private static final Logger LOGGER = Logger.getLogger(AsrService.class.getName());

    // ====== 百度云配置 ======
    private static final String API_KEY = "IyMeXrLqYoR6b3gaU5kV5c3n";
    private static final String SECRET_KEY = "hRKK58sCzFCtJEpfJIIu8yioo8btaHGS";

    private static final OkHttpClient CLIENT = new OkHttpClient();

    /**
     * 获取 access_token
     */
    private static String getAccessToken() throws Exception {
        String url = "https://aip.baidubce.com/oauth/2.0/token" +
                "?grant_type=client_credentials" +
                "&client_id=" + API_KEY +
                "&client_secret=" + SECRET_KEY;

        Request request = new Request.Builder().url(url).get().build();

        try (Response response = CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("获取token失败: " + response);
            }
            String body = response.body().string();
            JSONObject json = new JSONObject(body);
            return json.getString("access_token");
        }
    }

    /**
     * 从 WAV 文件头中读取采样率（小端序）
     */
    private static int getWavSampleRate(File wavFile) {
        try (RandomAccessFile raf = new RandomAccessFile(wavFile, "r")) {
            // 检查文件最小长度（44字节标准头）
            if (raf.length() < 44) {
                LOGGER.warning("WAV文件过小，使用默认采样率16000");
                return 16000;
            }

            // 验证 RIFF 和 WAVE 标记
            byte[] riff = new byte[4];
            raf.read(riff);
            if (!new String(riff).equals("RIFF")) {
                LOGGER.warning("不是标准RIFF格式，使用默认采样率16000");
                return 16000;
            }

            // 跳过4字节文件大小 + 4字节WAVE
            raf.skipBytes(8);

            // 验证 fmt 标记
            byte[] fmt = new byte[4];
            raf.read(fmt);
            if (!new String(fmt).equals("fmt ")) {
                LOGGER.warning("找不到fmt子块，使用默认采样率16000");
                return 16000;
            }

            // 跳过4字节子块大小 + 2字节音频格式 + 2字节声道数
            raf.skipBytes(8);

            // 读取采样率（第24-28字节，小端序）
            byte[] rateBytes = new byte[4];
            raf.read(rateBytes);
            int sampleRate = (rateBytes[0] & 0xFF) |
                    ((rateBytes[1] & 0xFF) << 8) |
                    ((rateBytes[2] & 0xFF) << 16) |
                    ((rateBytes[3] & 0xFF) << 24);

            LOGGER.info("检测到WAV采样率: " + sampleRate + "Hz");
            return sampleRate;

        } catch (Exception e) {
            LOGGER.warning("读取WAV采样率失败: " + e.getMessage() + "，使用默认16000");
            return 16000;
        }
    }

    /**
     * 语音识别
     */
    public static String recognize(File audioFile) {
        try {
            LOGGER.info("开始识别文件: " + audioFile.getAbsolutePath()
                    + ", 大小: " + audioFile.length() + " bytes"
                    + ", 格式: " + getFileExtension(audioFile));

            byte[] audioBytes = Files.readAllBytes(audioFile.toPath());
            String speech = Base64.getEncoder().encodeToString(audioBytes);

            String token = getAccessToken();

            JSONObject json = new JSONObject();
            String format = getFileExtension(audioFile).toLowerCase();

            // 支持的格式检查
            if (!format.equals("wav") && !format.equals("pcm") &&
                    !format.equals("amr") && !format.equals("m4a")) {
                LOGGER.warning("未知格式: " + format + "，默认按wav处理");
                format = "wav";
            }

            // ✅ 自动检测采样率
            int sampleRate = 16000;
            if (format.equals("wav") || format.equals("pcm")) {
                sampleRate = getWavSampleRate(audioFile);
            }

            json.put("format", format);
            json.put("rate", sampleRate);        // ✅ 使用实际检测的采样率
            json.put("channel", 1);              // 单声道
            json.put("cuid", "chat-app");
            json.put("token", token);
            json.put("len", audioBytes.length);
            json.put("speech", speech);

            RequestBody body = RequestBody.create(
                    json.toString(),
                    MediaType.parse("application/json; charset=utf-8")
            );

            Request request = new Request.Builder()
                    .url("https://vop.baidubce.com/server_api")
                    .post(body)
                    .addHeader("Content-Type", "application/json")
                    .build();

            try (Response response = CLIENT.newCall(request).execute()) {
                String resp = response.body().string();
                LOGGER.info("百度ASR原始响应: " + resp);

                JSONObject result = new JSONObject(resp);
                int errNo = result.getInt("err_no");

                if (errNo != 0) {
                    String errMsg = result.optString("err_msg", "未知错误");
                    LOGGER.severe("ASR失败, 错误码: " + errNo + ", 错误信息: " + errMsg);
                    return "";
                }

                JSONArray arr = result.getJSONArray("result");
                String text = arr.getString(0);

                LOGGER.info("ASR识别结果: " + text);
                return text;
            }

        } catch (Exception e) {
            LOGGER.severe("ASR异常: " + e.getMessage());
            e.printStackTrace();
            return "";
        }
    }

    private static String getFileExtension(File file) {
        String name = file.getName();
        int lastIndex = name.lastIndexOf(".");
        return lastIndex > 0 ? name.substring(lastIndex + 1) : "";
    }
}