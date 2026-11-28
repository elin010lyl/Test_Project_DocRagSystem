-- ============================================================================
-- 课程知识库问答系统 · 建表脚本（M0 交付物）
-- 对应文档：《系统设计说明书》第 5.4 节数据字典（逐字段对齐）
-- 目标环境：MySQL 8.x（CHECK 约束需 8.0.16+），字符集 utf8mb4
-- 执行方式：Navicat 打开本文件 → 全选执行；或命令行 mysql -uroot -p < doc_rag_system.sql
-- 说明：本脚本仅建表结构。预置账号（teacher1 / admin1）由后端 M1 首次启动时
--       以 BCrypt 哈希写入（避免明文密码入库），见《项目里程碑计划》M1。
-- ============================================================================

-- 0. 建库（若已在 Navicat 手动创建可跳过这两行）
CREATE DATABASE IF NOT EXISTS doc_rag_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE doc_rag_system;

-- ----------------------------------------------------------------------------
-- 1. user 账号表（FR-账号-01）
-- ----------------------------------------------------------------------------
CREATE TABLE `user` (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username   VARCHAR(50)  NOT NULL COMMENT '登录名，唯一（注册校验+UK 兜底）',
    password   VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希，不存明文',
    name       VARCHAR(50)  NOT NULL COMMENT '显示昵称',
    role       VARCHAR(10)  NOT NULL COMMENT 'student / teacher / admin',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    CONSTRAINT chk_user_role CHECK (role IN ('student', 'teacher', 'admin'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '三类角色账号表';

-- ----------------------------------------------------------------------------
-- 2. document 文档表（FR-文档-01～07，状态机 + 逻辑删除）
-- ----------------------------------------------------------------------------
CREATE TABLE document (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    title         VARCHAR(200) NOT NULL COMMENT '文档标题（必填）',
    file_name     VARCHAR(255) NOT NULL COMMENT '原始文件名',
    file_path     VARCHAR(255) NOT NULL COMMENT '服务器存储路径（UUID 重命名）',
    file_format   VARCHAR(10)  NOT NULL COMMENT 'docx / md / pptx（BR-文档-09 白名单）',
    file_size     BIGINT       NOT NULL COMMENT '字节数，≤ 20MB（20×1024×1024=20971520）',
    uploader_id   BIGINT       NOT NULL COMMENT '创建人（自审校验依据，BR-文档-03）',
    status        VARCHAR(20)  NOT NULL DEFAULT 'draft' COMMENT 'draft/pending/parsing/published/rejected/parse_failed/offline',
    deleted       TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除标记（BR-文档-07，0/1）',
    reject_reason VARCHAR(500) NULL COMMENT '驳回原因（驳回必填，重传后保留可查）',
    fail_reason   VARCHAR(500) NULL COMMENT '解析失败原因',
    excerpt       VARCHAR(500) NULL COMMENT '解析后生成的内容摘要（审核卡片展示）',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    submitted_at  DATETIME     NULL COMMENT '提交审核时间',
    published_at  DATETIME     NULL COMMENT '发布时间',
    PRIMARY KEY (id),
    KEY idx_doc_uploader (uploader_id),
    KEY idx_doc_status (status),
    KEY idx_doc_deleted (deleted),
    KEY idx_doc_created (created_at),
    CONSTRAINT fk_doc_uploader FOREIGN KEY (uploader_id) REFERENCES `user` (id),
    CONSTRAINT chk_doc_format CHECK (file_format IN ('docx', 'md', 'pptx')),
    CONSTRAINT chk_doc_size CHECK (file_size > 0 AND file_size <= 20971520)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课程资料文档表（状态机+逻辑删除）';

-- ----------------------------------------------------------------------------
-- 3. doc_segment 片段表（FR-知识库-01，仅"已发布"文档片段进入检索索引）
-- ----------------------------------------------------------------------------
CREATE TABLE doc_segment (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    document_id BIGINT       NOT NULL COMMENT '所属文档',
    seq         INT          NOT NULL COMMENT '文档内段序（从 1 起）',
    location    VARCHAR(100) NOT NULL COMMENT '定位展示（如"4.1节""第3章-2段"）',
    content     TEXT         NOT NULL COMMENT '片段正文（检索与生成依据）',
    token_count INT          NULL COMMENT '片段 token 数（分段调参记录）',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_seg_doc_seq (document_id, seq),
    CONSTRAINT fk_seg_document FOREIGN KEY (document_id) REFERENCES document (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '解析分段与定位表';

-- ----------------------------------------------------------------------------
-- 4. qa_record 问答记录表（FR-记录-01、FR-问答-01，含两类降级留痕）
-- ----------------------------------------------------------------------------
CREATE TABLE qa_record (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    student_id  BIGINT       NOT NULL COMMENT '提问人（数据范围校验，BR-记录-01）',
    question    VARCHAR(500) NOT NULL COMMENT '问题原文（非空校验 BR-问答-01）',
    answer_type VARCHAR(20)  NOT NULL COMMENT 'normal / no_evidence / model_unavailable（降级标记）',
    answer      TEXT         NULL COMMENT '答案正文（降级时为空）',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提问时间',
    PRIMARY KEY (id),
    KEY idx_qa_student (student_id),
    KEY idx_qa_created (created_at),
    CONSTRAINT fk_qa_student FOREIGN KEY (student_id) REFERENCES `user` (id),
    CONSTRAINT chk_qa_type CHECK (answer_type IN ('normal', 'no_evidence', 'model_unavailable'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '问答记录表（正常+降级均入库）';

-- ----------------------------------------------------------------------------
-- 5. qa_source 来源引用表（FR-来源-01、ADR-06 快照：下架/删除后历史可读）
-- ----------------------------------------------------------------------------
CREATE TABLE qa_source (
    id                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    qa_record_id       BIGINT       NOT NULL COMMENT '所属问答',
    segment_id         BIGINT       NOT NULL COMMENT '引用片段（追溯原文用）',
    doc_title_snapshot VARCHAR(200) NOT NULL COMMENT '文档名快照（ADR-06）',
    location_snapshot  VARCHAR(100) NOT NULL COMMENT '位置快照（ADR-06）',
    snippet            TEXT         NOT NULL COMMENT '引用摘录快照（ADR-06）',
    seq                INT          NOT NULL DEFAULT 1 COMMENT '来源序号（答案内展示顺序）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_source_record_seq (qa_record_id, seq),
    KEY idx_source_segment (segment_id),
    CONSTRAINT fk_source_record FOREIGN KEY (qa_record_id) REFERENCES qa_record (id),
    CONSTRAINT fk_source_segment FOREIGN KEY (segment_id) REFERENCES doc_segment (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '来源引用快照表';

-- ----------------------------------------------------------------------------
-- 6. feedback 反馈表（FR-反馈-01/02、ADR-04：qa_record_id 唯一=同一问答限一条）
-- ----------------------------------------------------------------------------
CREATE TABLE feedback (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    qa_record_id  BIGINT       NOT NULL COMMENT '关联问答；UK 兜底"同一问答限一条"（ADR-04）',
    student_id    BIGINT       NOT NULL COMMENT '反馈人（须为记录本人）',
    type          VARCHAR(10)  NOT NULL COMMENT 'useful / useless（必选，BR-反馈-01）',
    `comment`     VARCHAR(500) NULL COMMENT '备注说明（comment 为 MySQL 关键字，加反引号）',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '反馈时间',
    review_status VARCHAR(10)  NOT NULL DEFAULT 'pending' COMMENT 'pending/confirmed/ignored（复核状态）',
    reviewed_by   BIGINT       NULL COMMENT '复核管理员（留痕）',
    reviewed_at   DATETIME     NULL COMMENT '复核时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_feedback_record (qa_record_id),
    CONSTRAINT fk_feedback_record FOREIGN KEY (qa_record_id) REFERENCES qa_record (id),
    CONSTRAINT fk_feedback_student FOREIGN KEY (student_id) REFERENCES `user` (id),
    CONSTRAINT fk_feedback_reviewer FOREIGN KEY (reviewed_by) REFERENCES `user` (id),
    CONSTRAINT chk_feedback_type CHECK (type IN ('useful', 'useless')),
    CONSTRAINT chk_feedback_review CHECK (review_status IN ('pending', 'confirmed', 'ignored'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '反馈表（与问答一对一，ADR-04）';

-- ----------------------------------------------------------------------------
-- 7. audit_log 审计日志表（BR-文档-08：跨角色关键操作统一留痕）
-- ----------------------------------------------------------------------------
CREATE TABLE audit_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    operator_id BIGINT       NULL COMMENT '操作人（系统动作为 NULL）',
    action      VARCHAR(50)  NOT NULL COMMENT '提交审核/审核通过/审核驳回/下架/重新上架/逻辑删除/重试解析/解析成功/解析失败/复核反馈',
    target_type VARCHAR(30)  NOT NULL COMMENT 'document / feedback',
    target_id   BIGINT       NOT NULL COMMENT '目标对象 id',
    detail      VARCHAR(500) NULL COMMENT '结论或原因（如驳回原因）',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_audit_action (action),
    KEY idx_audit_target (target_type, target_id),
    CONSTRAINT fk_audit_operator FOREIGN KEY (operator_id) REFERENCES `user` (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '关键操作审计留痕表';

-- ============================================================================
-- 执行后验证：应返回 7 行（audit_log, dataset..., 无多余表）
-- ============================================================================
SHOW TABLES;
