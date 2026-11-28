package cn.xxx.doc_rag_system.rag;

import cn.xxx.doc_rag_system.config.RagProperties;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 向量化客户端（MOD-03/04 共用）。选型 Q-02：智谱 embedding-3，OpenAI 兼容 /embeddings。
 * - 批量向量化（每批 ≤16 条），失败重试 1 次，仍失败抛异常交由调用方降级/置解析失败；
 * - 未配置 API Key 时 isConfigured()=false：不发起调用（AC-问答-03 模型断开基础功能可用的前提）。
 */
@Component
public class EmbeddingClient {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingClient.class);
    /** 每批条数上限：控制单请求体积（embedding-3 接口限制内） */
    private static final int BATCH_SIZE = 16;

    private final RagProperties props;
    private final RestClient restClient;

    public EmbeddingClient(RagProperties props) {
        this.props = props;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(props.getTimeoutSeconds() * 1000);
        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .defaultHeader("Authorization", "Bearer " + props.getApiKey())
                .build();
    }

    public boolean isConfigured() {
        return props.getApiKey() != null && !props.getApiKey().isBlank();
    }

    /** 批量向量化：与入参顺序一致（按响应 index 归位） */
    public List<float[]> embed(List<String> texts) {
        List<float[]> out = new ArrayList<>(texts.size());
        for (int from = 0; from < texts.size(); from += BATCH_SIZE) {
            List<String> batch = texts.subList(from, Math.min(from + BATCH_SIZE, texts.size()));
            out.addAll(embedBatch(batch));
        }
        return out;
    }

    public float[] embedOne(String text) {
        return embedBatch(List.of(text)).get(0);
    }

    private List<float[]> embedBatch(List<String> batch) {
        if (!isConfigured()) {
            throw new IllegalStateException("未配置模型服务 API Key（app.rag.api-key / GLM_API_KEY）");
        }
        long start = System.currentTimeMillis();
        JsonNode resp = withRetry(() -> restClient.post()
                .uri(props.getEmbeddingUrl())
                .body(new EmbeddingRequest(props.getEmbeddingModel(), batch, props.getEmbeddingDimensions()))
                .retrieve()
                .body(JsonNode.class), "向量化");
        List<float[]> vectors = new ArrayList<>(batch.size());
        JsonNode data = resp == null ? null : resp.path("data");
        if (data == null || !data.isArray() || data.isEmpty()) {
            throw new IllegalStateException("向量化响应缺少 data 字段");
        }
        for (JsonNode item : data) {
            JsonNode arr = item.path("embedding");
            float[] v = new float[arr.size()];
            for (int i = 0; i < arr.size(); i++) {
                v[i] = (float) arr.get(i).asDouble();
            }
            vectors.add(v);
        }
        log.debug("向量化 {} 条耗时 {}ms", batch.size(), System.currentTimeMillis() - start);
        return vectors;
    }

    /** API-15 约定：超时/失败重试 1 次，超限抛异常走降级 */
    private <T> T withRetry(java.util.function.Supplier<T> call, String action) {
        IllegalStateException last = null;
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                return call.get();
            } catch (Exception e) {
                last = new IllegalStateException(action + "调用失败（第 " + attempt + " 次）："
                        + rootMessage(e), e);
                log.warn("{}：{}", last.getMessage(), e.toString());
            }
        }
        throw last;
    }

    public static String rootMessage(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
        }
        String msg = t.getMessage();
        return msg == null ? t.getClass().getSimpleName() : msg;
    }

    /** /embeddings 请求体（OpenAI 兼容格式） */
    record EmbeddingRequest(String model, List<String> input, Integer dimensions) {
    }
}
