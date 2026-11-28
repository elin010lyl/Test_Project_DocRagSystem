package cn.xxx.doc_rag_system.service;

import cn.xxx.doc_rag_system.common.BizException;
import cn.xxx.doc_rag_system.common.ErrorCode;
import cn.xxx.doc_rag_system.common.LoginUser;
import cn.xxx.doc_rag_system.config.RagProperties;
import cn.xxx.doc_rag_system.dto.AskRequest;
import cn.xxx.doc_rag_system.dto.AskResult;
import cn.xxx.doc_rag_system.dto.QaRecordVO;
import cn.xxx.doc_rag_system.dto.QaSourceItem;
import cn.xxx.doc_rag_system.entity.QaRecord;
import cn.xxx.doc_rag_system.entity.QaSource;
import cn.xxx.doc_rag_system.mapper.QaRecordMapper;
import cn.xxx.doc_rag_system.mapper.QaSourceMapper;
import cn.xxx.doc_rag_system.rag.EmbeddingClient;
import cn.xxx.doc_rag_system.rag.IndexEntry;
import cn.xxx.doc_rag_system.rag.InMemoryVectorIndex;
import cn.xxx.doc_rag_system.rag.LlmClient;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * MOD-04 检索问答（M4 真实 RAG 链路）＋ MOD-05 问答记录。
 * ask 编排（设计书 3.2 图-2 / 6.3 API-15）：
 * ① 问题非空校验（BR-问答-01，空 → B0201）→ ② 问题向量化 → ③ 进程内索引余弦 top-K
 * （仅"已发布"片段，BR-文档-01）→ ④ 基于片段生成 → ⑤ 组装来源快照（ADR-06）→
 * ⑥ 事务保存 qa_record + qa_source（FR-记录-01）。
 * 两类降级（FR-降级-01/BR-降级-01，HTTP 200 + answer_type，非错误响应）：
 * - 检索为空（或索引未就绪）→ no_evidence；
 * - 向量化/生成调用失败或超时（含 1 次重试）→ model_unavailable（对应 6.4 S0001 场景）。
 * 降级同样入库留痕；记录保存失败不阻断答案返回（FR-记录-01 异常处理）。
 */
@Service
public class QaService {

    private static final Logger log = LoggerFactory.getLogger(QaService.class);

    /** question 入库上限（qa_record.question VARCHAR(500)） */
    private static final int QUESTION_MAX_LEN = 500;

    private final QaRecordMapper qaRecordMapper;
    private final QaSourceMapper qaSourceMapper;
    private final EmbeddingClient embeddingClient;
    private final LlmClient llmClient;
    private final InMemoryVectorIndex vectorIndex;
    private final RagProperties ragProperties;
    private final TransactionTemplate tx;

    public QaService(QaRecordMapper qaRecordMapper,
                     QaSourceMapper qaSourceMapper,
                     EmbeddingClient embeddingClient,
                     LlmClient llmClient,
                     InMemoryVectorIndex vectorIndex,
                     RagProperties ragProperties,
                     PlatformTransactionManager transactionManager) {
        this.qaRecordMapper = qaRecordMapper;
        this.qaSourceMapper = qaSourceMapper;
        this.embeddingClient = embeddingClient;
        this.llmClient = llmClient;
        this.vectorIndex = vectorIndex;
        this.ragProperties = ragProperties;
        this.tx = new TransactionTemplate(transactionManager);
    }

    /** API-15 POST /api/qa/ask（Q-05 已确认仅学生提问，角色由拦截器保证） */
    public AskResult ask(LoginUser loginUser, AskRequest req) {
        String question = req == null || req.getQuestion() == null ? "" : req.getQuestion().trim();
        if (question.isEmpty()) {
            throw new BizException(ErrorCode.QUESTION_REQUIRED);
        }
        if (question.length() > QUESTION_MAX_LEN) {
            throw new BizException(ErrorCode.PARAM_INVALID, "问题内容不能超过 " + QUESTION_MAX_LEN + " 字");
        }

        // ① 问题向量化：模型服务不可用（未配置 Key / 超时 / 异常）→ model_unavailable 降级
        float[] queryVector;
        try {//调用嵌入模型，把一句话变成 float[] 向量。
            queryVector = embeddingClient.embedOne(question);
        } catch (Exception e) {
            log.warn("问题向量化失败，走 model_unavailable 降级：{}", e.getMessage());
            return degraded(loginUser, question, "model_unavailable", "回答服务暂时不可用，请稍后重试");
        }

        // ② 余弦 top-K 检索（索引仅含"已发布且未删除"片段，BR-文档-01）；为空 → no_evidence 降级
        List<InMemoryVectorIndex.Scored> hits =
                vectorIndex.topK(queryVector, ragProperties.getTopK(), ragProperties.getScoreThreshold());
        if (hits.isEmpty()) {
            log.info("检索为空（索引片段 {} 个），走 no_evidence 降级", vectorIndex.segmentCount());
            return degraded(loginUser, question, "no_evidence",
                    "知识库中没有找到与该问题相关的课程资料，请换个问法，或确认相关资料已提交并审核发布");
        }

        // ③ 基于片段生成答案：调用失败/超时（已含 1 次重试）→ model_unavailable 降级
        String answer;
        try {
            answer = llmClient.generate(question, hits);
        } catch (Exception e) {
            log.warn("答案生成失败，走 model_unavailable 降级：{}", e.getMessage());
            return degraded(loginUser, question, "model_unavailable", "回答服务暂时不可用，请稍后重试");
        }

        // ④ 组装来源快照（ADR-06）+ 事务保存 qa_record + qa_source
        List<QaSourceItem> sources = new ArrayList<>();
        List<IndexEntry> hitEntries = new ArrayList<>();
        for (int i = 0; i < hits.size(); i++) {
            IndexEntry e = hits.get(i).entry();
            QaSourceItem item = new QaSourceItem();
            item.setDocTitle(e.getDocTitle());
            item.setLocation(e.getLocation());
            item.setSnippet(e.getContent());
            item.setSeq(i + 1);
            sources.add(item);
            hitEntries.add(e);
        }
        AskResult result = new AskResult();
        result.setAnswerType("normal");
        result.setAnswer(answer);
        result.setSources(sources);
        saveNormalRecord(loginUser, question, answer, sources, hitEntries, result);
        return result;
    }

    /** 降级路径：HTTP 200 + answer_type 标记，同样入库留痕（FR-降级-01/FR-记录-01） */
    private AskResult degraded(LoginUser loginUser, String question, String type, String message) {
        AskResult result = new AskResult();
        result.setAnswerType(type);
        result.setAnswer(null);
        result.setMessage(message);
        try {
            QaRecord record = new QaRecord();
            record.setStudentId(loginUser.getId());
            record.setQuestion(question);
            record.setAnswerType(type);
            qaRecordMapper.insert(record);
            result.setRecordId(record.getId());
            result.setRecordSaved(true);
        } catch (Exception e) {
            log.warn("问答记录保存失败（答案仍返回）：{}", e.getMessage());
            result.setRecordSaved(false);
        }
        return result;
    }

    /** 正常路径：qa_record + N 条 qa_source 同一事务（设计书 5.5 第 3 条）；失败仅提示"记录未保存" */
    private void saveNormalRecord(LoginUser loginUser, String question, String answer,
                                  List<QaSourceItem> sources, List<IndexEntry> hitEntries, AskResult result) {
        try {
            Long recordId = tx.execute(status -> {
                QaRecord record = new QaRecord();
                record.setStudentId(loginUser.getId());
                record.setQuestion(question);
                record.setAnswerType("normal");
                record.setAnswer(answer);
                qaRecordMapper.insert(record);
                for (int i = 0; i < sources.size(); i++) {
                    QaSourceItem item = sources.get(i);
                    IndexEntry entry = hitEntries.get(i);
                    QaSource source = new QaSource();
                    source.setQaRecordId(record.getId());
                    source.setSegmentId(entry.getSegmentId());
                    source.setDocTitleSnapshot(item.getDocTitle());
                    source.setLocationSnapshot(item.getLocation());
                    source.setSnippet(item.getSnippet());
                    source.setSeq(item.getSeq());
                    qaSourceMapper.insert(source);
                    item.setQaRecordId(record.getId());
                }
                return record.getId();
            });
            result.setRecordId(recordId);
            result.setRecordSaved(true);
        } catch (Exception e) {
            log.warn("问答记录/来源快照保存失败（答案仍返回）：{}", e.getMessage());
            result.setRecordSaved(false);
        }
    }

    /** 查询数据范围（BR-记录-01）：学生仅本人（studentId 过滤）、教师/管理员全部只读 */
    public List<QaRecordVO> myRecords(Long studentId, String keyword, String type,
                                      LocalDate from, LocalDate to) {
        return withSources(qaRecordMapper.findRecords(studentId, keyword, type, from, to));
    }

    /** API-17 全部问答记录（教师只读/管理员） */
    public List<QaRecordVO> allRecords(String keyword, String type, LocalDate from, LocalDate to) {
        return withSources(qaRecordMapper.findRecords(null, keyword, type, from, to));
    }

    /** 批量装配来源引用快照（避免每条记录一次查询） */
    private List<QaRecordVO> withSources(List<QaRecordVO> records) {
        List<Long> ids = records.stream().map(QaRecordVO::getId).toList();
        if (ids.isEmpty()) {
            return records;
        }
        Map<Long, List<QaSourceItem>> byRecord = qaSourceMapper.selectByRecordIds(ids).stream()
                .collect(Collectors.groupingBy(QaSourceItem::getQaRecordId));
        for (QaRecordVO vo : records) {
            List<QaSourceItem> sources = byRecord.get(vo.getId());
            if (sources != null) {
                vo.setSources(sources);
            }
        }
        return records;
    }
}
