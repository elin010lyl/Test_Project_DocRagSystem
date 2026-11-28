package cn.xxx.doc_rag_system.config;

import cn.xxx.doc_rag_system.entity.Feedback;
import cn.xxx.doc_rag_system.entity.QaRecord;
import cn.xxx.doc_rag_system.entity.User;
import cn.xxx.doc_rag_system.mapper.FeedbackMapper;
import cn.xxx.doc_rag_system.mapper.QaRecordMapper;
import cn.xxx.doc_rag_system.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 预置数据初始化。
 * M1：teacher1 / admin1 预置账号，密码统一 123456，BCrypt 哈希入库（避免明文密码入库）。
 * M3：补充演示学生 student1 与演示问答记录/反馈（里程碑计划 M3"提问接口完成前，
 *     用降级路径与测试数据写入记录，保证查询页面可验证"），仅 qa_record 表为空时写入，幂等。
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserMapper userMapper;
    private final QaRecordMapper qaRecordMapper;
    private final FeedbackMapper feedbackMapper;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserMapper userMapper, QaRecordMapper qaRecordMapper,
                           FeedbackMapper feedbackMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.qaRecordMapper = qaRecordMapper;
        this.feedbackMapper = feedbackMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        ensureAccount("teacher1", "演示教师", "teacher");
        ensureAccount("admin1", "演示管理员", "admin");
        Long studentId = ensureAccount("student1", "演示学生", "student");
        seedDemoRecords(studentId);
    }

    /** 预置账号（幂等：已存在则跳过），返回账号 id */
    private Long ensureAccount(String username, String name, String role) {
        User existing = userMapper.findByUsername(username);
        if (existing != null) {
            return existing.getId();
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("123456"));
        user.setName(name);
        user.setRole(role);
        userMapper.insert(user);
        log.info("已写入预置账号：{}（{}，密码 BCrypt 已加密）", username, role);
        return user.getId();
    }

    /**
     * M3 演示数据（仅 qa_record 为空时写入）：覆盖三种 answer_type，
     * 反馈演示数据挂在无依据记录上、保持待复核，供管理员复核演示。
     */
    private void seedDemoRecords(Long studentId) {
        if (qaRecordMapper.countAll() > 0) {
            log.info("已存在问答记录，跳过 M3 演示数据写入");
            return;
        }
        Long normalId = insertRecord(studentId, "数据结构课程的第一章主要讲了哪些内容？", "normal",
                "第一章为绪论，主要介绍数据结构的基本概念、逻辑结构与存储结构的区别，"
                        + "以及算法的时间复杂度与空间复杂度分析方法（演示数据，正式回答随 M4 检索生成）。");
        Long noEvidenceId = insertRecord(studentId, "操作系统期末考试的范围是什么？", "no_evidence", null);
        insertRecord(studentId, "帮我直接写一篇课程论文", "model_unavailable", null);

        Feedback feedback = new Feedback();
        feedback.setQaRecordId(noEvidenceId);
        feedback.setStudentId(studentId);
        feedback.setType("useless");
        feedback.setComment("希望老师尽快补充考试范围相关的课程资料。");
        feedbackMapper.insert(feedback);
        log.info("已写入 M3 演示数据：3 条问答记录（normal/no_evidence/model_unavailable）+ 1 条待复核反馈（QR-{}）",
                normalId);
    }

    private Long insertRecord(Long studentId, String question, String answerType, String answer) {
        QaRecord record = new QaRecord();
        record.setStudentId(studentId);
        record.setQuestion(question);
        record.setAnswerType(answerType);
        record.setAnswer(answer);
        qaRecordMapper.insert(record);
        return record.getId();
    }
}
