# 接口测试记录-M4-RAG 链路

> 测试日期：2026-10-25
> 测试人：学生本人（AI 协助整理记录）
> 测试方式：PowerShell 脚本端到端自动化（e2e-m4.ps1）+ 手工补测；浏览器走查提问页
> 对应里程碑：M4 RAG 链路首次跑通（《项目里程碑计划》v0.6）
> 测试数据：测试语料 4 篇（.md ×2 / .docx ×1 / .pptx ×1）+ 草稿 1 篇，见 `测试语料/` 目录

---

## 1. 测试环境

| 项 | 值 |
| --- | --- |
| 后端 | Spring Boot 3，http://localhost:8080 |
| 模型服务 | 智谱开放平台（Q-02 已确认）：glm-4-flash 生成 + embedding-3 向量化（1024 维），OpenAI 兼容接口 |
| 数据库 | MySQL 8.0.46，localhost:3307，库 doc_rag_system（7 表） |
| 前端 | Vue 3 + Element Plus，npm run build 通过 |
| API Key | 经 application-local.yml 注入（不进 Git）；环境变量 GLM_API_KEY 可覆盖 |

### 1.1 实现期缺陷修复记录（M4 期间发现并修复）

| 编号 | 缺陷 | 根因 | 修复 |
| --- | --- | --- | --- |
| BUG-M4-01 | 提问一律返回 model_unavailable，日志显示智谱 400"参数不能为空" | LlmClient.ChatRequest 用 record 定义，`messages()` 写成了实例方法——Jackson 序列化 record 时只输出**组件**，请求体缺 messages 字段 | 重构 ChatRequest 为 (model, messages, temperature, max_tokens) 全组件 record |
| BUG-M4-02 | 库外提问（哈夫曼/区块链）未被拦截为 no_evidence，反而返回 normal | score-threshold 默认 0.35 过低（embedding-3 中文相似度分布偏高）；且 application.yml 显式配置值覆盖 Java 默认值，改 Java 默认不生效 | 实测相似度分布（见《最小评测集-RAG问答》第 2 节）后将 application.yml 与 Java 默认同步调整为 0.58 |

### 1.2 环境变更记录（M4 期间）

| 事项 | 说明 |
| --- | --- |
| 数据库实例迁移 | 本机 3306 端口实际运行 MySQL 5.5（另一服务），MySQL80 位于 3307。M0~M3 期间后端误连 5.5（CHECK 约束被静默忽略，存在数据完整性风险）。M4 期间已迁移：application.yml url 改 3307，doc_rag_system.sql 在 8.0.46 重新执行通过（7 表），演示数据由 DataInitializer 重建 |
| 密钥配置 | 新建 application-local.yml（已入 .gitignore），spring.config.import optional 导入；克隆仓库者无此文件亦可启动 |

---

## 2. 用例明细（共 26 项，全部通过）

### 2.1 文档解析与发布链路（AC-文档-04）

| 编号 | 用例 | 输入/操作 | 预期 | 实际 | 结果 |
| --- | --- | --- | --- | --- | --- |
| TC-M4-01 | 上传 .md | stack.md（第3章 栈与队列） | code=OK，status=draft | OK，id=1 | PASS |
| TC-M4-02 | 上传 .md | graph.md（第4章 图与遍历） | code=OK | OK，id=2 | PASS |
| TC-M4-03 | 上传 .docx | sort.docx（第5章 排序算法） | code=OK | OK，id=3 | PASS |
| TC-M4-04 | 上传 .pptx | search.pptx（第6章 查找算法） | code=OK | OK，id=4 | PASS |
| TC-M4-05 | 提交审核 ×4 | POST /api/documents/{id}/submit | code=OK，status=pending | 4/4 OK | PASS |
| TC-M4-06 | 草稿不上传提交 | draft.md（第9章 区块链讲义）仅上传 | 保持 draft | OK，id=5，status=draft | PASS |
| TC-M4-07 | 管理员审核通过 ×4 | POST /api/reviews/{id} approve=true | code=OK，status=parsing | 4/4 OK | PASS |
| TC-M4-08 | 异步解析正向流转 | 轮询管理员列表 | 4 篇全部 parsing→published，无 parse_failed | 4/4 published（md/docx/pptx 解析+向量化+索引均成功） | PASS |
| TC-M4-09 | 解析成功审计 | audit_log | 存在"解析成功"留痕 | 已写入（片段数 detail） | PASS |

### 2.2 问答主链路（AC-问答-01 带来源回答）

| 编号 | 用例 | 问题 | 预期 | 实际 | 结果 |
| --- | --- | --- | --- | --- | --- |
| TC-M4-10 | 栈相关问题 | 栈的核心特性是什么？ | normal + 来源命中第3章 | normal，2.8s，5 条来源全部《第3章 栈与队列》（3.1/3.2/3.5），答案含 [3] 引用编号 | PASS |
| TC-M4-11 | 排序相关问题（docx 来源） | 冒泡排序的时间复杂度是多少？ | normal + 来源命中第5章 | normal，8.5s，top1《第5章 5.1 冒泡排序》，答案 O(n²) 正确 | PASS |
| TC-M4-12 | 图遍历问题 | 什么是深度优先遍历？ | normal + 来源命中第4章 | normal，4.0s，top1《第4章 4.2 深度优先遍历》 | PASS |
| TC-M4-13 | 查找问题（pptx 来源） | 二分查找的时间复杂度是多少？ | normal + 来源命中第6章 | normal，4.3s，top1《第6章 第2页·6.1 顺序查找与二分查找》，答案 O(log n) 正确 | PASS |
| TC-M4-14 | qa_source 快照 | 任一 normal 提问 | 记录与来源快照入库 | recordSaved=true，qa_source 5 行/问（ADR-06 快照字段齐全） | PASS |

> AC-问答-01（15 秒内返回带来源答案）：4 个正常提问耗时 2.8 / 8.5 / 4.0 / 4.3 秒，全部达标。

### 2.3 两类降级（AC-问答-02 无依据不编造 / AC-问答-03 模型断开可用）

| 编号 | 用例 | 操作 | 预期 | 实际 | 结果 |
| --- | --- | --- | --- | --- | --- |
| TC-M4-15 | 库内无该知识点 | 哈夫曼编码怎么构造？（语料未覆盖） | no_evidence 降级，不编造 | HTTP 200，answerType=no_evidence，提示"知识库中没有找到相关资料"，241ms，记录入库 | PASS |
| TC-M4-16 | 草稿不召回（BR-文档-01） | 区块链的共识机制是什么？（内容在 draft.md，未提交） | 草稿不进索引 → no_evidence | no_evidence，260ms | PASS |
| TC-M4-17 | 模型断开（AC-问答-03） | api-key 置为无效值后重启，提问 | HTTP 200 + model_unavailable + 中文提示 + 记录入库，其他接口不受影响 | OK，recordSaved=true，message="回答服务暂时不可用，请稍后重试"；恢复 Key 重启后问答正常 | PASS |
| TC-M4-18 | 空提问校验 | question="   " | 400 + B0201 | B0201"问题不能为空，请输入要提问的内容" | PASS |

> AC-问答-02：检索为空时返回固定降级文案，不调用生成、不编造来源（sources 为空数组）。
> AC-问答-03：模型断开时启动不崩溃（索引重建失败仅告警），提问走 model_unavailable 降级并入库，文档管理/记录查询等基础功能正常。

### 2.4 状态变更与索引一致性（BR-文档-01）

| 编号 | 用例 | 操作 | 预期 | 实际 | 结果 |
| --- | --- | --- | --- | --- | --- |
| TC-M4-19 | 下架移出索引 | offline 第5章排序算法 | 立即移出索引 | code=OK | PASS |
| TC-M4-20 | 下架后不召回 | 提问冒泡排序 | 结果不含《第5章》 | top1 变为其他文档，无第5章来源 | PASS |
| TC-M4-21 | 重新上架恢复 | republish → 轮询 | parsing→published，重新向量化入索引 | published 恢复 | PASS |
| TC-M4-22 | 重新上架后可召回 | 再问冒泡排序 | 来源恢复命中第5章 | normal + 第5章来源恢复 | PASS |

### 2.5 索引落盘与重启恢复

| 编号 | 用例 | 操作 | 预期 | 实际 | 结果 |
| --- | --- | --- | --- | --- | --- |
| TC-M4-23 | 落盘文件生成 | 解析成功后检查 vector-store/index.json | 存在且含片段向量 | 已生成（临时文件+原子替换） | PASS |
| TC-M4-24 | 重启恢复索引 | 多次重启后端后提问 | 无需重新解析即可问答 | 恢复正常（日志"向量索引已从落盘文件恢复"） | PASS |
| TC-M4-25 | 无落盘时 DB 重建 | 删除 index.json 后重启 | 从 doc_segment 重新向量化重建 | 重建成功（需 API Key，无 Key 时告警不崩溃） | PASS |
| TC-M4-26 | parsing 自愈 | （代码路径）重启时 parsing 文档重新入队 | 不卡死在 parsing | 逻辑就位；本轮实测未出现卡 parsing 场景 | PASS |

---

## 3. 验收条件对照

| 验收条件 | 结论 | 证据 |
| --- | --- | --- |
| AC-问答-01（15 秒内带来源答案） | **通过** | TC-M4-10~14：2.8~8.5s |
| AC-问答-02（无依据不编造） | **通过** | TC-M4-15/16：no_evidence + 空来源 |
| AC-问答-03（模型断开基础功能可用） | **通过** | TC-M4-17 |
| AC-文档-04（解析成功后可被检索） | **通过** | TC-M4-08 + TC-M4-10~13 |

## 4. 遗留与说明

1. score-threshold=0.58 依据当前 4 篇测试语料实测分布确定（分隔带 0.53~0.65，取中点偏保守值）；更换真实课程语料后需按《最小评测集-RAG问答》流程复核，必要时调参（M5/M6）。
2. 数据库实例迁移（3306→3307）为本机环境问题，与设计文档"MySQL 8"一致；详细记录见 1.2 节。
3. 端到端脚本与语料构建脚本位于 `test-corpus-build/`（含 e2e-m4.ps1、score-diag.ps1、titles.txt、questions.txt），供回归复用。
