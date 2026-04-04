package shukangbao.ai.rag;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * 向量化客户端，支持 API embedding 和本地 n-gram 兜底。
 */
public class EmbeddingClient {

    private static final Logger LOGGER = Logger.getLogger(EmbeddingClient.class.getName());

    private String apiKey;
    private String apiUrl;
    private String model;
    private boolean useApi = false;
    private int vectorDim = 1024;

    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    private static final int LOCAL_VECTOR_DIM = 128;
    private static final int N_GRAM = 2;

    public EmbeddingClient() {
        loadConfig();
    }

    private void loadConfig() {
        try (InputStream is = getClass().getClassLoader()
                .getResourceAsStream("shukangbao/ai/airep/resources/config.properties")) {
            if (is != null) {
                Properties props = new Properties();
                props.load(is);

                apiKey = props.getProperty("embedding.api.key", "");
                apiUrl = props.getProperty("embedding.api.url", "https://open.bigmodel.cn/api/paas/v4/embeddings");
                model = props.getProperty("embedding.model", "embedding-3");

                useApi = !apiKey.isEmpty();
                if (useApi) {
                    LOGGER.info("[EmbeddingClient] 使用 API 模式: " + model);
                } else {
                    LOGGER.info("[EmbeddingClient] 使用本地 n-gram 模式（未配置 API Key）");
                }
            }
        } catch (IOException e) {
            LOGGER.warning("[EmbeddingClient] 配置加载失败，使用本地模式");
        }
    }

    public double[] embed(String text) {
        if (useApi) {
            try {
                return embedViaApi(text);
            } catch (Exception e) {
                LOGGER.warning("[EmbeddingClient] API 调用失败，回退本地模式: " + e.getMessage());
                return embedLocal(text);
            }
        }
        return embedLocal(text);
    }

    private double[] embedViaApi(String text) throws IOException {
        JSONObject requestBody = new JSONObject()
                .put("model", model)
                .put("input", text);

        Request request = new Request.Builder()
                .url(apiUrl)
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(requestBody.toString(), MediaType.parse("application/json")))
                .build();

        try (Response response = HTTP_CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("API 返回错误: " + response.code());
            }

            String responseBody = response.body().string();
            JSONObject json = new JSONObject(responseBody);
            JSONArray embedding = json.getJSONArray("data")
                    .getJSONObject(0)
                    .getJSONArray("embedding");

            vectorDim = embedding.length();
            double[] vector = new double[vectorDim];
            for (int i = 0; i < vectorDim; i++) {
                vector[i] = embedding.getDouble(i);
            }
            return vector;
        }
    }

    private double[] embedLocal(String text) {
        double[] vector = new double[LOCAL_VECTOR_DIM];

        for (int i = 0; i <= text.length() - N_GRAM; i++) {
            String gram = text.substring(i, i + N_GRAM);
            int hash = Math.abs(gram.hashCode()) % LOCAL_VECTOR_DIM;
            vector[hash] += 1.0;
        }

        double norm = 0;
        for (double v : vector) {
            norm += v * v;
        }
        norm = Math.sqrt(norm);
        if (norm > 0) {
            for (int i = 0; i < vector.length; i++) {
                vector[i] /= norm;
            }
        }
        return vector;
    }

    public int getVectorDim() {
        return useApi ? vectorDim : LOCAL_VECTOR_DIM;
    }

    public static double cosineSimilarity(double[] a, double[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("向量维度不匹配");
        }
        double dot = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB) + 1e-10);
    }

    public static void main(String[] args) {
        EmbeddingClient client = new EmbeddingClient();

        String text1 = "高血压患者应该注意什么？";
        String text2 = "血压高怎么办？";
        String text3 = "糖尿病饮食建议";

        double[] v1 = client.embed(text1);
        double[] v2 = client.embed(text2);
        double[] v3 = client.embed(text3);

        LOGGER.info("向量维度: " + v1.length);
        LOGGER.info("相似度(血压-血压): " + String.format("%.4f", cosineSimilarity(v1, v2)));
        LOGGER.info("相似度(血压-糖尿病): " + String.format("%.4f", cosineSimilarity(v1, v3)));
    }
}
