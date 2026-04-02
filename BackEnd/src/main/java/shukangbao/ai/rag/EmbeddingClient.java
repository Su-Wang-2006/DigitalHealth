package shukangbao.ai.rag;

import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

/**
 * 向量化客户端 - 支持真正的神经网络Embedding
 * 
 * 支持：智谱AI、DeepSeek、OpenAI等Embedding API
 * 如果API调用失败，自动回退到本地n-gram方法
 */
public class EmbeddingClient {

    // API配置
    private String apiKey;
    private String apiUrl;
    private String model;
    private boolean useApi = false;

    // 向量维度（API返回的维度，智谱是1024维）
    private int vectorDim = 1024;

    // HTTP客户端
    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    // 本地备用参数
    private static final int LOCAL_VECTOR_DIM = 128;
    private static final int N_GRAM = 2;

    public EmbeddingClient() {
        loadConfig();
    }

    /**
     * 加载配置
     */
    private void loadConfig() {
        try (InputStream is = getClass().getClassLoader()
                .getResourceAsStream("shukangbao/ai/airep/resources/config.properties")) {
            if (is != null) {
                Properties props = new Properties();
                props.load(is);

                // 读取Embedding配置
                apiKey = props.getProperty("embedding.api.key", "");
                apiUrl = props.getProperty("embedding.api.url", "https://open.bigmodel.cn/api/paas/v4/embeddings");
                model = props.getProperty("embedding.model", "embedding-3");

                useApi = !apiKey.isEmpty();
                if (useApi) {
                    System.out.println("[EmbeddingClient] 使用API模式: " + model);
                } else {
                    System.out.println("[EmbeddingClient] 使用本地n-gram模式（未配置API Key）");
                }
            }
        } catch (IOException e) {
            System.out.println("[EmbeddingClient] 配置加载失败，使用本地模式");
        }
    }

    /**
     * 将文本转换为向量
     */
    public double[] embed(String text) {
        if (useApi) {
            try {
                return embedViaApi(text);
            } catch (Exception e) {
                System.out.println("[EmbeddingClient] API调用失败，回退本地模式: " + e.getMessage());
                return embedLocal(text);
            }
        }
        return embedLocal(text);
    }

    /**
     * 通过API获取向量（智谱AI格式，兼容OpenAI）
     */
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
                throw new IOException("API返回错误: " + response.code());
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

    /**
     * 本地n-gram向量化（备用方案）
     */
    private double[] embedLocal(String text) {
        double[] vector = new double[LOCAL_VECTOR_DIM];

        for (int i = 0; i <= text.length() - N_GRAM; i++) {
            String gram = text.substring(i, i + N_GRAM);
            int hash = Math.abs(gram.hashCode()) % LOCAL_VECTOR_DIM;
            vector[hash] += 1.0;
        }

        // L2归一化
        double norm = 0;
        for (double v : vector)
            norm += v * v;
        norm = Math.sqrt(norm);
        if (norm > 0) {
            for (int i = 0; i < vector.length; i++) {
                vector[i] /= norm;
            }
        }
        return vector;
    }

    /**
     * 获取当前向量维度
     */
    public int getVectorDim() {
        return useApi ? vectorDim : LOCAL_VECTOR_DIM;
    }

    /**
     * 计算余弦相似度
     */
    public static double cosineSimilarity(double[] a, double[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("向量维度不匹配");
        }
        double dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB) + 1e-10);
    }

    // 测试
    public static void main(String[] args) {
        EmbeddingClient client = new EmbeddingClient();

        String text1 = "高血压患者应该注意什么";
        String text2 = "血压高怎么办";
        String text3 = "糖尿病饮食建议";

        double[] v1 = client.embed(text1);
        double[] v2 = client.embed(text2);
        double[] v3 = client.embed(text3);

        System.out.println("\n向量维度: " + v1.length);
        System.out.println("相似度(血压-血压): " + String.format("%.4f", cosineSimilarity(v1, v2)));
        System.out.println("相似度(血压-糖尿病): " + String.format("%.4f", cosineSimilarity(v1, v3)));
    }
}
