# M6 badcase 修复记录

| 项目 | 内容 |
| --- | --- |
| 里程碑 | M6 修复与回归（第 11–13 周） |
| 修复日期 | 2026-10-31 |
| 修复范围 | 索引与数据库一致性、状态流转边界、权限边界 |
| 回归结果 | 37/37 全部通过（见《回归用例清单-M6》） |
| RAG 评测 | 6/6 全部通过（见《最小评测集-RAG问答》第 3 节 M6 复测） |

---

## 1. BUG-M6-01：QA 记录保存失败（索引陈旧片段引用）

### 1.1 现象

M5 e2e 测试在数据库重置后首次运行时，`ask Q1 normal with sources` 步骤返回 `type=normal srcs=5` 但 `recordId` 为空，后续反馈步骤全部返回 `S0002`（服务器内部错误）。

### 1.2 根因

`qa_source` 表有外键约束 `fk_source_segment` 引用 `doc_segment(id)`。当向量索引（`vector-store/index.json`）从磁盘加载时，其中包含上一次运行遗留的片段 ID。若数据库被重新创建（表清空、自增 ID 重置），这些旧片段 ID 在新数据库中不存在。

学生提问时，`top-K` 检索返回的部分命中条目带有陈旧 `segmentId`。`QaService.saveNormalRecord` 在事务内插入 `qa_source` 时触发外键约束失败，导致**整个事务回滚**——`qa_record` 也未能保存。学生虽拿到答案，但 `recordId` 为空，无法提交反馈。

```
堆栈关键信息：
SQLIntegrityConstraintViolationException: Cannot add or update a child row:
  a foreign key constraint fails (`doc_rag_system`.`qa_source`,
  CONSTRAINT `fk_source_segment` FOREIGN KEY (`segment_id`) REFERENCES `doc_segment` (`id`))
```

### 1.3 触发条件

- 数据库被重置（`doc_rag_system.sql` 重新执行）但 `vector-store/index.json` 未删除；
- 或 `doc_segment` 行被物理删除但索引未同步清理（正常流程中 `replaceDocument` 会覆盖，此为防御性兜底）。

### 1.4 修复方案

在 `KnowledgeService.restore()` 启动恢复流程中，**从磁盘加载索引后立即与数据库做一致性校验**：查询当前全部"已发布且未删除"片段的 ID 集合，移除索引中 `segmentId` 不在该集合内的陈旧条目，并将清理后的索引重新落盘。

涉及修改：

| 文件 | 改动 |
| --- | --- |
| `DocSegmentMapper.java` | 新增 `findPublishedSegmentIds()`：查询已发布片段 ID 集合 |
| `InMemoryVectorIndex.java` | 新增 `pruneStaleEntries(Set<Long> validSegmentIds)`：移除陈旧条目并落盘 |
| `KnowledgeService.java` | `restore()` 在 `loadIfExists` 成功后调用 `pruneStaleEntries` |

核心代码（`KnowledgeService.restore`）：

```java
if (restored) {
    try {
        List<Long> validIds = docSegmentMapper.findPublishedSegmentIds();
        int removed = vectorIndex.pruneStaleEntries(new HashSet<>(validIds));
        if (removed > 0) {
            persistIndexQuietly();
        }
    } catch (Exception e) {
        log.warn("索引一致性校验失败（不阻塞启动，提问可能走降级）：{}", e.getMessage());
    }
}
```

### 1.5 验证

- 启动日志输出：`索引一致性清理：移除 34 条陈旧片段引用（有效片段 10 个）`
- M5 e2e 重跑：26/26 全部通过，`recordId` 正常返回，反馈流程恢复
- M6 回归测试：37/37 全部通过

---

## 2. 状态流转与权限边界验证（回归覆盖，无新增缺陷）

M6 回归测试对文档状态机全部流转路径与角色权限边界做了系统性覆盖，**未发现新增缺陷**，全部 37 项通过。覆盖范围详见《回归用例清单-M6》。

### 2.1 状态流转矩阵（22 项）

| 流转 | 类型 | 预期错误码 | 结果 |
| --- | --- | --- | --- |
| draft → offline | 非法 | B0105 | PASS |
| draft → approve | 非法 | B0108 | PASS |
| draft → pending | 合法 | — | PASS |
| pending → submit | 非法 | B0104 | PASS |
| pending → offline | 非法 | B0105 | PASS |
| pending → rejected | 合法 | — | PASS |
| rejected → offline | 非法 | B0105 | PASS |
| rejected → submit | 非法 | B0104 | PASS |
| rejected → pending (resubmit) | 合法 | — | PASS |
| pending → parsing (approve) | 合法 | — | PASS |
| parsing → published (async) | 合法 | — | PASS |
| published → submit | 非法 | B0104 | PASS |
| published → approve | 非法 | B0108 | PASS |
| published → offline | 合法 | — | PASS |
| offline → submit | 非法 | B0104 | PASS |
| offline → approve | 非法 | B0108 | PASS |
| offline → parsing (republish) | 合法 | — | PASS |
| republish parsing → published | 合法 | — | PASS |
| published → deleted | 合法 | — | PASS |
| deleted → offline | 非法 | B0105 | PASS |
| deleted → delete | 非法 | B0105 | PASS |

### 2.2 权限边界矩阵（15 项）

学生被拒（A0002）：`/documents/my`、`/reviews`、`/documents/all`、`/records/all`、`/feedbacks/all`、`offline`、`feedback review`；
教师被拒（A0002）：`/reviews`、`/documents/all`、`offline`、`feedback review`、`/qa/ask`；
教师可访问：`/records/all`、`/feedbacks/all`；
未登录被拒（A0001）：`/documents/my`。

### 2.3 并发审核（1 项）

两个管理员会话同时审核同一待审核文档，结果一胜一负：第一个成功（`OK`，状态变 `parsing`），第二个因条件更新未命中返回 `B0108`（`该文档已被处理，请刷新列表后查看最新状态`）。

### 2.4 驳回原因必填（3 项）

驳回未填原因 → `B0107`；驳回原因为空白 → `B0107`；驳回填写原因 → 成功 `rejected`。

### 2.5 自审拒绝（1 项）

教师尝试审核本人上传的文档 → `A0002`（角色拦截器拒绝，审核接口仅管理员可调用）。

---

## 3. 修复文件清单

| 文件 | 改动说明 |
| --- | --- |
| `backend/.../mapper/DocSegmentMapper.java` | 新增 `findPublishedSegmentIds()` 方法 |
| `backend/.../rag/InMemoryVectorIndex.java` | 新增 `pruneStaleEntries()` 方法 |
| `backend/.../service/KnowledgeService.java` | `restore()` 增加索引一致性校验步骤 |
| `test-corpus-build/e2e-m6-regression.ps1` | 新增 M6 回归测试脚本（37 项） |
| `test-corpus-build/setup-m6-eval.ps1` | 新增评测语料准备脚本 |
| `test-corpus-build/run-m6-eval.ps1` | 新增 RAG 评测执行脚本 |
