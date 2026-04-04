package shukangbao.ai.chat;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONObject;
import shukangbao.ai.common.ResourceConfigSupport;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.util.Base64;
import java.util.Properties;
import java.util.logging.Logger;

public class AsrService {

    private static final Logger LOGGER = Logger.getLogger(AsrService.class.getName());
    private static final String CONFIG_PATH = "shukangbao/ai/chat/resources/config.properties";
    private static final String DEFAULT_API_KEY = null;
    private static final String DEFAULT_SECRET_KEY = null;

    private static final String API_KEY;
    private static final String SECRET_KEY;
    private static final OkHttpClient CLIENT = new OkHttpClient();
    private static String initError;

    static {
        Properties properties = ResourceConfigSupport.loadProperties(CONFIG_PATH);
        API_KEY = ResourceConfigSupport.resolveSetting(
                properties,
                "baidu.asr.api.key",
                "digitalhealth.chat.baiduAsrApiKey",
                "DIGITALHEALTH_CHAT_BAIDU_ASR_API_KEY",
                DEFAULT_API_KEY
        );
        SECRET_KEY = ResourceConfigSupport.resolveSetting(
                properties,
                "baidu.asr.secret.key",
                "digitalhealth.chat.baiduAsrSecretKey",
                "DIGITALHEALTH_CHAT_BAIDU_ASR_SECRET_KEY",
                DEFAULT_SECRET_KEY
        );

        if (!ResourceConfigSupport.isNotBlank(API_KEY)) {
            initError = "缺少百度语音识别 API Key 配置";
        } else if (!ResourceConfigSupport.isNotBlank(SECRET_KEY)) {
            initError = "缺少百度语音识别 Secret Key 配置";
        }
    }

    private AsrService() {
    }

    public static boolean isReady() {
        return initError == null;
    }

    public static String getInitError() {
        return initError;
    }

    private static String getAccessToken() throws Exception {
        String url = "https://aip.baidubce.com/oauth/2.0/token"
                + "?grant_type=client_credentials"
                + "&client_id=" + API_KEY
                + "&client_secret=" + SECRET_KEY;

        Request request = new Request.Builder().url(url).get().build();

        try (Response response = CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("获取百度 ASR token 失败: " + response);
            }
            String body = response.body().string();
            JSONObject json = new JSONObject(body);
            return json.getString("access_token");
        }
    }

    private static int getWavSampleRate(File wavFile) {
        try (RandomAccessFile raf = new RandomAccessFile(wavFile, "r")) {
            if (raf.length() < 44) {
                LOGGER.warning("WAV 文件过小，使用默认采样率 16000");
                return 16000;
            }

            byte[] riff = new byte[4];
            raf.read(riff);
            if (!new String(riff).equals("RIFF")) {
                LOGGER.warning("不是标准 RIFF 格式，使用默认采样率 16000");
                return 16000;
            }

            raf.skipBytes(8);

            byte[] fmt = new byte[4];
            raf.read(fmt);
            if (!new String(fmt).equals("fmt ")) {
                LOGGER.warning("未找到 fmt 数据块，使用默认采样率 16000");
                return 16000;
            }

            raf.skipBytes(8);

            byte[] rateBytes = new byte[4];
            raf.read(rateBytes);
            int sampleRate = (rateBytes[0] & 0xFF)
                    | ((rateBytes[1] & 0xFF) << 8)
                    | ((rateBytes[2] & 0xFF) << 16)
                    | ((rateBytes[3] & 0xFF) << 24);

            LOGGER.info("检测到 WAV 采样率: " + sampleRate + "Hz");
            return sampleRate;
        } catch (Exception e) {
            LOGGER.warning("读取 WAV 采样率失败: " + e.getMessage() + "，使用默认值 16000");
            return 16000;
        }
    }

    public static String recognize(File audioFile) {
        try {
            if (!isReady()) {
                LOGGER.severe(initError);
                return "";
            }

            LOGGER.info("开始识别文件: " + audioFile.getAbsolutePath()
                    + ", 大小: " + audioFile.length() + " bytes"
                    + ", 格式: " + getFileExtension(audioFile));

            byte[] audioBytes = Files.readAllBytes(audioFile.toPath());
            String speech = Base64.getEncoder().encodeToString(audioBytes);

            String token = getAccessToken();

            JSONObject json = new JSONObject();
            String format = getFileExtension(audioFile).toLowerCase();
            if (!format.equals("wav") && !format.equals("pcm")
                    && !format.equals("amr") && !format.equals("m4a")) {
                LOGGER.warning("未知格式: " + format + "，默认按 wav 处理");
                format = "wav";
            }

            int sampleRate = 16000;
            if (format.equals("wav") || format.equals("pcm")) {
                sampleRate = getWavSampleRate(audioFile);
            }

            json.put("format", format);
            json.put("rate", sampleRate);
            json.put("channel", 1);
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
                LOGGER.info("百度 ASR 原始响应: " + resp);

                JSONObject result = new JSONObject(resp);
                int errNo = result.getInt("err_no");

                if (errNo != 0) {
                    String errMsg = result.optString("err_msg", "未知错误");
                    LOGGER.severe("ASR 失败, 错误码: " + errNo + ", 错误信息: " + errMsg);
                    return "";
                }

                JSONArray arr = result.getJSONArray("result");
                String text = arr.getString(0);

                LOGGER.info("ASR 识别结果: " + text);
                return text;
            }
        } catch (Exception e) {
            LOGGER.severe("ASR 异常: " + e.getMessage());
            return "";
        }
    }

    private static String getFileExtension(File file) {
        String name = file.getName();
        int lastIndex = name.lastIndexOf(".");
        return lastIndex > 0 ? name.substring(lastIndex + 1) : "";
    }
}
