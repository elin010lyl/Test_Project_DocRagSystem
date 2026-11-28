package cn.xxx.doc_rag_system.rag;

import cn.xxx.doc_rag_system.config.RagProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 生成客户端（MOD-04）。选型 Q-02：智谱 glm-4-flash，OpenAI 兼容 /chat/completions。
 * 提示词约束：仅依据提供的片段回答、标注 [编号]，资料不足时明确说明（BR-降级-01"无依据不编造"的生成侧约束）。
 * 调用失败/超时（含 1 次重试，API-15 约定）抛异常 → QaService 降级 model_unavailable。
 */
@Component
public class LlmClient {

    private static final Logger log = LoggerFactory.getLogger(LlmClient.class);

    private static final String SYSTEM_PROMPT = """
            你是课程知识库问答助手，面向选课学生解答课程资料中的问题。要求：
            1. 只依据下面提供的资料片段回答，禁止使用资料之外的知识，禁止编造；
            2. 回答使用简体中文，结构清晰、简洁准确，先给结论再作说明；
            3. 引用资料内容时在句末标注对应编号（如 [1]）；
            4. 如果资料片段不足以回答问题，直接回答："知识库中的资料未覆盖该问题，建议补充相关课程资料。"
            """;

    private final RagProperties props;
    private final RestClient restClient;

    public LlmClient(RagProperties props) {
        this.props = props;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(props.getTimeoutSeconds() * 1000);
        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .defaultHeader("Authorization", "Bearer " + props.getApiKey())
                .build();
    }

    /** 基于检索片段生成答案；入参为 top-K 命中（已按相似度降序，编号从 1 起） */
    public String generate(String question, List<InMemoryVectorIndex.Scored> hits) {
        StringBuilder context = new StringBuilder();
        for (int i = 0; i < hits.size(); i++) {
            IndexEntry e = hits.get(i).entry();
            if (i > 0) {
                context.append("\n\n");
            }
            context.append("【").append(i + 1).append("】《").append(e.getDocTitle()).append("》")
                    .append(e.getLocation()).append("：").append(e.getContent());
        }
        String userPrompt = "学生问题：" + question + "\n\n课程资料片段：\n" + context;
        long start = System.currentTimeMillis();
        JsonNode resp = retryableChat(userPrompt);
        JsonNode choices = resp == null ? null : resp.path("choices");
        if (choices == null || !choices.isArray() || choices.isEmpty()) {
            throw new IllegalStateException("生成响应缺少 choices 字段");
        }
        String content = choices.get(0).path("message").path("content").asText("");
        if (content.isBlank()) {
            throw new IllegalStateException("生成响应内容为空");
        }
        log.info("LLM 生成耗时 {}ms（{} 个片段）", System.currentTimeMillis() - start, hits.size());
        return content.trim();
    }

    private JsonNode retryableChat(String userPrompt) {
        IllegalStateException last = null;
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                return restClient.post()
                        .uri(props.getChatUrl())
                        .body(new ChatRequest(props.getChatModel(),
                                List.of(new ChatRequest.Message("system", SYSTEM_PROMPT),
                                        new ChatRequest.Message("user", userPrompt)),
                                0.3, props.getMaxTokens()))
                        .retrieve()
                        .body(JsonNode.class);
            } catch (Exception e) {
                last = new IllegalStateException("模型生成调用失败（第 " + attempt + " 次）："
                        + EmbeddingClient.rootMessage(e), e);
                log.warn("{}：{}", last.getMessage(), e.toString());
            }
        }
        throw last;
    }

    /**
     * /chat/completions 请求体（OpenAI 兼容格式）。
     * 注意：Jackson 只序列化 record 组件——messages 必须是组件而非实例方法（踩坑修复：
     * 方法形式的 messages() 不进 JSON，导致上游 400"参数不能为空"）。
     */
    record ChatRequest(String model, List<Message> messages, double temperature,
                       @JsonProperty("max_tokens") int maxTokens) {
        record Message(String role, String content) {
        }
    }
}
