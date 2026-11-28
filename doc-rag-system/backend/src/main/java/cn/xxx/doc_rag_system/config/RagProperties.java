package cn.xxx.doc_rag_system.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * RAG 组件配置（设计书 3.4 RagProperties / 8.2 配置注入）。
 * 密钥通过环境变量或本地 application.yml 注入，不进 Git 仓库（8.2 第 1 条）。
 * 选型 Q-02（2026-10-25 已确认）：智谱 GLM —— glm-4-flash 生成 + embedding-3 向量化，
 * OpenAI 兼容接口 https://open.bigmodel.cn/api/paas/v4。
 */
@Component
@ConfigurationProperties(prefix = "app.rag")
public class RagProperties {

    /** 智谱 API Key（${GLM_API_KEY:}，未配置时提问走 model_unavailable 降级） */
    private String apiKey = "";

    private String chatUrl = "https://open.bigmodel.cn/api/paas/v4/chat/completions";
    private String embeddingUrl = "https://open.bigmodel.cn/api/paas/v4/embeddings";
    private String chatModel = "glm-4-flash";
    private String embeddingModel = "embedding-3";
    /** embedding-3 支持的输出维度（256/512/1024/2048），控制落盘文件体积 */
    private int embeddingDimensions = 1024;
    /** 检索返回条数（设计书 6.3 API-15：top-K=5） */
    private int topK = 5;
    /**
     * 余弦相似度阈值，低于该值视为不相关（调参项，全部低于阈值→检索为空→no_evidence）。
     * 依据 2026-10-25 实测（embedding-3，测试语料 4 篇）：相关提问 top1 ≥ 0.65，
     * 库外提问 top1 ≤ 0.53，取分隔带中点偏保守值 0.58（评测记录见《最小评测集》）。
     */
    private double scoreThreshold = 0.58;
    /** 模型调用超时秒数（API-15：默认 30s，超限走降级） */
    private int timeoutSeconds = 30;
    /** 生成答案最大 token，约束延迟与长度 */
    private int maxTokens = 1024;
    /** 向量索引落盘目录（8.1：vector-store/，重启重建内存索引） */
    private String vectorStoreDir = "./vector-store";

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getChatUrl() {
        return chatUrl;
    }

    public void setChatUrl(String chatUrl) {
        this.chatUrl = chatUrl;
    }

    public String getEmbeddingUrl() {
        return embeddingUrl;
    }

    public void setEmbeddingUrl(String embeddingUrl) {
        this.embeddingUrl = embeddingUrl;
    }

    public String getChatModel() {
        return chatModel;
    }

    public void setChatModel(String chatModel) {
        this.chatModel = chatModel;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public void setEmbeddingModel(String embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public int getEmbeddingDimensions() {
        return embeddingDimensions;
    }

    public void setEmbeddingDimensions(int embeddingDimensions) {
        this.embeddingDimensions = embeddingDimensions;
    }

    public int getTopK() {
        return topK;
    }

    public void setTopK(int topK) {
        this.topK = topK;
    }

    public double getScoreThreshold() {
        return scoreThreshold;
    }

    public void setScoreThreshold(double scoreThreshold) {
        this.scoreThreshold = scoreThreshold;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(int maxTokens) {
        this.maxTokens = maxTokens;
    }

    public String getVectorStoreDir() {
        return vectorStoreDir;
    }

    public void setVectorStoreDir(String vectorStoreDir) {
        this.vectorStoreDir = vectorStoreDir;
    }
}
