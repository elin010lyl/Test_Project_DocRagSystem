package cn.xxx.doc_rag_system.rag;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 进程内向量索引（ADR-03：不引入独立向量库）。
 * - 仅保存"已发布且 deleted=0"文档的片段向量（BR-文档-01，双保险之一：入索引前再校验状态）；
 * - 检索：全量余弦相似度 top-K（语料 ≤ 数百片段，内存态足够，设计书 8.4）；
 * - 落盘：vector-store/index.json，重启加载重建（8.1 图-6）；写入为临时文件+原子替换。
 * 线程模型：解析线程写、提问线程读，统一用 synchronized 串行化，量小无瓶颈。
 */
@Component
public class InMemoryVectorIndex {

    private static final Logger log = LoggerFactory.getLogger(InMemoryVectorIndex.class);

    private final ObjectMapper objectMapper;
    /** documentId → 该文档的片段条目（检索按文档整批增删） */
    private final Map<Long, List<IndexEntry>> byDocument = new ConcurrentHashMap<>();

    public InMemoryVectorIndex(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /** 检索结果：条目 + 余弦相似度得分 */
    public record Scored(IndexEntry entry, double score) {
    }

    public synchronized void replaceDocument(Long documentId, List<IndexEntry> entries) {
        byDocument.put(documentId, List.copyOf(entries));
    }

    public synchronized void removeDocument(Long documentId) {
        byDocument.remove(documentId);
    }

    /**
     * 启动一致性校验：移除索引中 segmentId 不在 validSegmentIds 内的陈旧条目。
     * 场景：数据库重置但 vector-store/index.json 仍保留旧片段引用，
     * 若不清则 qa_source 写入时 FK 约束失败导致整条问答记录保存失败（BUG-M6-01）。
     * 返回被移除的条目数。
     */
    public synchronized int pruneStaleEntries(Set<Long> validSegmentIds) {
        Set<Long> valid = new HashSet<>(validSegmentIds);
        int removed = 0;
        for (Map.Entry<Long, List<IndexEntry>> entry : byDocument.entrySet()) {
            List<IndexEntry> kept = new ArrayList<>();
            for (IndexEntry e : entry.getValue()) {
                if (valid.contains(e.getSegmentId())) {
                    kept.add(e);
                } else {
                    removed++;
                }
            }
            if (kept.isEmpty()) {
                byDocument.remove(entry.getKey());
            } else {
                entry.setValue(List.copyOf(kept));
            }
        }
        if (removed > 0) {
            log.info("索引一致性清理：移除 {} 条陈旧片段引用（有效片段 {} 个）", removed, valid.size());
        }
        return removed;
    }

    public synchronized boolean hasDocument(Long documentId) {
        return byDocument.containsKey(documentId);
    }

    public synchronized int segmentCount() {
        return byDocument.values().stream().mapToInt(List::size).sum();
    }

    /** 余弦 top-K：阈值过滤 + 相似度倒序取前 K（API-15：K=5，阈值 0.35，调参项） */
    public synchronized List<Scored> topK(float[] query, int k, double threshold) {
        double qNorm = norm(query);
        if (qNorm == 0) {
            return List.of();
        }
        List<Scored> all = new ArrayList<>();
        for (List<IndexEntry> entries : byDocument.values()) {
            for (IndexEntry e : entries) {
                double score = dot(query, e.getVector()) / (qNorm * norm(e.getVector()));
                if (score >= threshold) {
                    all.add(new Scored(e, score));
                }
            }
        }
        all.sort(Comparator.comparingDouble(Scored::score).reversed());
        return all.size() > k ? all.subList(0, k) : all;
    }

    /** 落盘（临时文件 + 原子替换，避免写一半损坏） */
    public synchronized void save(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        List<IndexEntry> all = new ArrayList<>();
        byDocument.values().forEach(all::addAll);
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), all);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /** 启动恢复：文件存在则加载返回 true；不存在返回 false（交由调用方决定是否重建） */
    public synchronized boolean loadIfExists(Path file) throws IOException {
        if (!Files.exists(file)) {
            return false;
        }
        List<IndexEntry> all = objectMapper.readValue(file.toFile(), new TypeReference<List<IndexEntry>>() {
        });
        byDocument.clear();
        for (IndexEntry e : all) {
            byDocument.computeIfAbsent(e.getDocumentId(), id -> new ArrayList<>()).add(e);
        }
        log.info("向量索引已从落盘文件恢复：{} 份文档 / {} 个片段", byDocument.size(), all.size());
        return true;
    }

    private static double norm(float[] v) {
        double s = 0;
        for (float x : v) {
            s += x * x;
        }
        return Math.sqrt(s);
    }

    private static double dot(float[] a, float[] b) {
        int n = Math.min(a.length, b.length);
        double s = 0;
        for (int i = 0; i < n; i++) {
            s += (double) a[i] * b[i];
        }
        return s;
    }
}
