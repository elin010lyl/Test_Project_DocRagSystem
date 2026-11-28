# 答辩讲解文档：核心功能 RAG 问答 + 前后端连接方式

> 选用理由：RAG 问答（API-15 POST /api/qa/ask）是本项目立项的出发点，也是技术含量最高的功能——覆盖"向量化 → 余弦检索 → 基于片段生成 → 来源快照 → 事务落库"完整链路，同时天然引出前后端连接的全部环节（axios 封装、Vite 代理、Session 会话、拦截器链、注解权限、统一响应体）。讲解顺序为：**页面总览 → 业务闭环演示 → 进代码讲完整流程 → 前后端连接**，从"看得见的界面"自然过渡到"看不见的代码"。

---

## 〇、开场前 5 分钟的现场准备

| 要打开的东西 | 具体操作 |
|---|---|
| 后端服务 | IDEA 启动 `DocRagSystemApplication`（8080 端口），确认控制台无报错 |
| 前端服务 | 终端执行 `npm run dev`（5173 端口） |
| 浏览器窗口 1 | 停在登录页，准备演示（演示账号均为 `123456`：`student1` / `teacher1` / `admin1`，见 `DataInitializer.java` 第 41-45 行） |
| 浏览器窗口 2 | 提前打开现成插图 `docs/报告插图/图4-2-提问处理链路图.html`、`图4-1-总体架构图.html`（可直接投屏） |
| 演示文件 | 准备一个小的 `.md` 课程资料文件（教师上传环节用），**提前试一次上传→审核→解析全流程，确认解析完成** |
| IDE 标签页 | 按讲解顺序提前排好（见下表），讲时直接切 tab |

IDE 标签页按顺序：

1. `frontend/src/views/StudentAskView.vue`（前端页面）
2. `frontend/src/api/qa.js` + `frontend/src/api/http.js`（前端 API 层）
3. `frontend/vite.config.js`（代理配置）
4. `backend/.../controller/QaController.java` → `backend/.../config/RoleInterceptor.java`
5. `backend/.../service/QaService.java`（核心编排）
6. `backend/.../rag/LlmClient.java`（生成客户端）

---

## 一、第一环节：系统页面总览（约 1 分钟）

**动作**：浏览器停在登录页，边切换边口头过一遍，不要逐页深讲。

**台词（开场）**：

> "系统是面向《数据结构》课程的知识库问答平台，共三个角色、九个页面。核心业务是一套闭环：**老师上传课程资料 → 管理员审核发布 → 学生基于已发布资料提问 → 提问记录和反馈可追溯，反馈由管理员复核**。下面先快速过一遍页面。"

**导航结构图（讲解主线）**：

```
登录页 /login（登录 + 学生注册两个 Tab）
   │ 登录成功 → 路由守卫按角色分流（homeOf）
   ├── 学生  /student ──── ① 提问求助           ② 问答记录
   │                     (/student/ask)       (/student/records)
   ├── 教师  /teacher ──── ③ 我的文档           ④ 问答与反馈（只读）
   │                     (/teacher/docs)      (/teacher/records)
   └── 管理员 /admin ──── ⑤ 文档审核           ⑥ 全部文档       ⑦ 记录与反馈
                         (/admin/review)    (/admin/docs)    (/admin/records)
```

**页面清单（照着表快速过）**：

| 页面 | 路由 | 一句话介绍 |
|---|---|---|
| 登录页 | `/login` | 登录 + 学生自助注册，登录后按角色跳转各自首页 |
| 提问求助 | `/student/ask` | **核心页面**：输入问题，答案带来源引用可展开核实，可提交反馈 |
| 问答记录 | `/student/records` | 本人全部提问、答案与反馈，点卡片看完整回答与来源 |
| 我的文档 | `/teacher/docs` | 教师上传课程资料（.docx/.md/.pptx，≤20MB），提交审核、驳回后重传 |
| 问答与反馈 | `/teacher/records` | 全部学生问答记录只读视图，用于了解学生常见疑问点 |
| 文档审核 | `/admin/review` | 待审核队列：通过才解析入库，驳回必填原因，且不能审核本人上传的文档 |
| 全部文档 | `/admin/docs` | 全量资料管理：下架、重新上架、重试解析、逻辑删除 |
| 记录与反馈 | `/admin/records` | 两个 Tab：全部问答记录 + 反馈复核（复核留痕写审计日志） |

---

## 二、第二环节：业务闭环演示操作（约 2 分钟）

**讲解原则**：每个操作只说一句"这一步在做什么"，不展开实现——实现细节留给第三环节的代码讲解。

| 步骤 | 账号 | 页面 | 现场操作 | 一句台词 |
|---|---|---|---|---|
| 1 | `teacher1` | 我的文档 | 点「上传文档」→ 填标题 → 选 `.md` 文件 → 提交审核 | "老师上传一份《数据结构》讲义，提交后进入待审核状态" |
| 2 | `admin1` | 文档审核 | 在队列中找到该文档 → 点「通过」 | "管理员审核通过后文档才会解析入库——**未发布的资料绝不会被学生检索到**；驳回则必须填原因，老师端能看到" |
| 3 | `student1` | 提问求助 | 输入「什么是栈的后进先出？」→ 提问 → 等答案出现 → 展开"来源引用"摘录 | "学生提问，答案不是模型编的，是从刚发布的资料里检索依据生成的，[1]、[2] 编号对应下方来源，点开摘录可核实" |
| 4 | `student1` | 问答记录 | 切到「问答记录」→ 点「查看详情」 | "每次提问自动落库，随时回看" |
| 5 | `admin1` | 记录与反馈 | 切「反馈复核」Tab → 对学生反馈点复核 | "学生对回答提交'有用/没用'反馈，管理员复核，复核动作写审计日志留痕——业务闭环到此完成" |

**控时提示**：若解析较慢，步骤 3 直接用**已提前发布好的文档**提问，闭环演示和核心提问演示分离，避免现场等解析翻车。

---

## 三、第三环节：进代码讲核心功能完整流程（约 4 分钟）

> 承接台词："刚才 2 分钟里，学生提问那一步背后发生了什么？现在进代码，把这一次提问的完整流程走一遍。"

### 3.1 前端入口（IDE → StudentAskView.vue）

**文件**：`frontend/src/views/StudentAskView.vue`
**位置**：`ask()` 函数，[第 193-215 行](file:///c:/Users/Administrator/Downloads/doc-rag-system-workspace/doc-rag-system/frontend/src/views/StudentAskView.vue#L193-L215)

**文件 2**：`frontend/src/api/qa.js`，`askQuestion()`，[第 6-9 行](file:///c:/Users/Administrator/Downloads/doc-rag-system-workspace/doc-rag-system/frontend/src/api/qa.js#L6-L9)

```js
export function askQuestion(question) {
  // 提问链路含向量化+检索+生成（模型调用 30s 超时+1 次重试），超时上限放宽到 90s
  return post('/qa/ask', { question }, { timeout: 90000 })
}
```

**台词**：

> "点击提问后，前端调用 `askQuestion()`，实际发的是一个 POST 请求。注意这里超时设了 90 秒，因为后端要做向量化加生成，普通 30 秒不够。"

### 3.2 后端编排（IDE → QaService.java）——本环节重点

**文件**：`backend/src/main/java/cn/xxx/doc_rag_system/service/QaService.java`
**位置**：`ask()` 方法，[第 74-129 行](file:///c:/Users/Administrator/Downloads/doc-rag-system-workspace/doc-rag-system/backend/src/main/java/cn/xxx/doc_rag_system/service/QaService.java#L74-L129)

**流程图（讲解主线）**：

```
学生问题："什么是栈的后进先出？"
        │
        ▼
① 参数校验        空问题 / 超 500 字 → 直接报错（BR-问答-01）
        │
        ▼
② 问题向量化      EmbeddingClient.embedOne(question) → 浮点向量
        │
        ▼
③ 余弦相似度检索   InMemoryVectorIndex.topK()，K=5、阈值 0.58
        │           索引里只有"审核已发布"的文档片段（未发布的检索不到）
        │           ← 检索为空？→ 走 no_evidence 降级（见 3.3）
        ▼
④ 基于片段生成     LlmClient.generate()：把问题 + top-K 片段拼进提示词
        │           提示词硬约束："只依据片段回答，禁止编造"
        ▼
⑤ 组装来源快照     文档名 / 位置 / 原文摘录（ADR-06）
        │
        ▼
⑥ 事务落库        同一事务写 qa_record + N 条 qa_source
        │           ← 保存失败不阻断答案返回，只提示"记录未保存"
        ▼
返回 { answerType:"normal", answer, sources[] }
```

**台词（重点句）**：

> "这一层是编排逻辑：向量化、检索、生成、落库四步串起来。检索只搜**已发布**的片段，所以老师没审核通过的资料绝不会泄题——这就是步骤 2 审核环节的意义；生成阶段的提示词明确约束'只依据片段回答'，这是'无依据不编造'在生成侧的保证。"

**补充指认**：`backend/.../rag/LlmClient.java` 的 `SYSTEM_PROMPT`，[第 23-29 行](file:///c:/Users/Administrator/Downloads/doc-rag-system-workspace/doc-rag-system/backend/src/main/java/cn/xxx/doc_rag_system/rag/LlmClient.java#L23-L29)，念第 1 条："只依据提供的资料片段回答，禁止编造"——讲这句就说明理解了 RAG 的本质。

### 3.3 降级设计（浏览器，回答"如果模型挂了怎么办"）

**动作**：提一个知识库没有的问题，例如「操作系统期末考试的范围是什么？」→ 页面出现黄色提示"知识库中没有找到相关依据"。

**文件**：`backend/.../service/QaService.java`
**位置**：`degraded()` 方法，[第 131-150 行](file:///c:/Users/Administrator/Downloads/doc-rag-system-workspace/doc-rag-system/backend/src/main/java/cn/xxx/doc_rag_system/service/QaService.java#L131-L150)

**台词**：

> "两类情况系统不会报错，而是返回 HTTP 200 加一个 `answer_type` 标记：检索不到依据返回 `no_evidence`，模型调用失败重试一次后仍失败返回 `model_unavailable`。**关键设计是：降级不编造答案，而且降级记录同样入库留痕**，学生能在问答记录里看到这次失败的提问。"

### 3.4 可追溯闭环（浏览器，回扣第二环节的演示）

**动作**：切回「问答记录」，展示刚才两条记录及来源引用详情。

**台词**：

> "刚才演示闭环时看到的记录页，数据就来自这里的第⑥步事务落库——演示和代码在这里对上了。"

---

## 四、第四环节：前后端如何连接（约 3 分钟）

**讲解前先放这张图**（也可直接投屏 `docs/报告插图/图4-1-总体架构图.html`）：

```
 浏览器 :5173 (Vue3)                      后端 :8080 (Spring Boot)
┌─────────────────────┐                ┌──────────────────────────────┐
│ StudentAskView.vue  │                │ ① LoginInterceptor  登录校验  │
│   ↓ 调用            │                │ ② RoleInterceptor   角色校验  │
│ api/qa.js           │  POST /api/    │     (@RequireRole("student")) │
│   ↓ 统一封装        │  qa/ask        │ ③ QaController               │
│ api/http.js (axios) │ ─────────────→ │     ↓                        │
│   baseURL:'/api'    │  (Vite 代理)   │   QaService → Mapper → MySQL │
│   withCredentials   │                │   QaService → 智谱模型 API    │
└─────────┬───────────┘                └──────────────┬───────────────┘
          │                                            │
          │      ④ 统一响应 Result{code,message,data}   │
          │ ←──────────────────────────────────────────┘
          ▼
   unwrap() 统一处理：
   code=OK    → 取 data 渲染页面
   code=A0001 → 清会话、跳登录页
   其他 code  → ElMessage 弹 Toast
```

讲解分四步，每步"指代码 + 一句话"：

### 第 1 步：请求怎么发出去的——Vite 代理解决跨域

**文件**：`frontend/vite.config.js`，[第 9-15 行](file:///c:/Users/Administrator/Downloads/doc-rag-system-workspace/doc-rag-system/frontend/vite.config.js#L9-L15)

```js
proxy: {
  '/api': {
    target: 'http://localhost:8080',
    changeOrigin: false
  }
}
```

**台词**：

> "前端所有请求都以 `/api` 开头，开发期由 Vite 把 `/api` 代理转发到 8080 后端，前后端端口不同但浏览器看到的是同源，**天然避免跨域**；上线后也可以用 Nginx 做同样的转发。"

### 第 2 步：身份怎么带过去的——Session Cookie

**文件**：`frontend/src/api/http.js`，[第 13-17 行](file:///c:/Users/Administrator/Downloads/doc-rag-system-workspace/doc-rag-system/frontend/src/api/http.js#L13-L17)，`withCredentials: true`

**台词**：

> "登录成功后后端把 `LoginUser` 存进 HttpSession，浏览器自动携带 JSESSIONID Cookie（axios 配了 `withCredentials`）。选 Session 而不是 JWT 是因为系统单体部署、无跨域会话需求，Session 服务端可主动踢下线，更符合课程资料管理的权限控制场景。"

### 第 3 步：后端怎么拦截的——拦截器链 + 注解权限

**文件 1**：`backend/.../config/RoleInterceptor.java`，[第 29-52 行](file:///c:/Users/Administrator/Downloads/doc-rag-system-workspace/doc-rag-system/backend/src/main/java/cn/xxx/doc_rag_system/config/RoleInterceptor.java#L29-L52)

**文件 2**：`backend/.../controller/QaController.java`，[第 30 行](file:///c:/Users/Administrator/Downloads/doc-rag-system-workspace/doc-rag-system/backend/src/main/java/cn/xxx/doc_rag_system/controller/QaController.java#L30) 的 `@RequireRole("student")`

**台词**：

> "登录校验和角色校验由两个拦截器在进入 Controller 前完成，权限就写在方法注解上，比如提问接口只允许 student 角色——**Controller 里看不到任何权限代码，业务是干净的**。角色不符直接返回 403 加错误码 A0002。刚才演示时教师账号看不到学生菜单、也调不了学生接口，就是这个拦截器在起作用。"

### 第 4 步：最直观的证据——当场打开 DevTools（强烈推荐，很加分）

**动作**：按 F12 打开 Network 面板，再提一次问，点击 `qa/ask` 请求，依次展示：

1. **General** → Request URL 是 `http://localhost:5173/api/qa/ask` → "注意端口是 5173，证明请求先到 Vite 再转发到 8080"
2. **Request Headers** → `Cookie: JSESSIONID=...` → "这就是会话凭证"
3. **Response** → JSON：`{"code":"OK","message":"成功","data":{...answer、sources...}}` → "统一响应结构，`data` 里就是答案和来源"

**然后指回前端解包**：`frontend/src/api/http.js` 的 `unwrap()`，[第 19-48 行](file:///c:/Users/Administrator/Downloads/doc-rag-system-workspace/doc-rag-system/frontend/src/api/http.js#L19-L48)

**台词**：

> "前端用 unwrap 函数统一消费响应：`OK` 取 data，`A0001` 未登录就清会话跳登录页，其他错误码弹 Toast——**错误处理集中在一处，页面组件不用重复写**。"

### 收尾台词（连接全部环节）

> "总结一下：前端 Vue 页面只负责交互，统一走 axios 封装发 `/api` 请求，Vite 代理转发到后端；后端拦截器管登录和权限，Controller 调 Service 编排业务，Service 再落 MySQL、调模型 API。响应统一为 Result 结构，前端按错误码统一处理。**刚才的三个角色九个页面，每一个按钮背后都是这样同一条链路**——这正是设计书里'接口清单'能直接对应到代码的原因。"

---

## 五、老师可能追问的 4 个问题（提前备好）

| 可能的追问 | 一句话回答 |
|---|---|
| 为什么用进程内向量索引，不用向量数据库？ | 课程资料规模在几百个片段量级，进程内余弦检索毫秒级完成，引入 Milvus 属于过度设计；索引抽象成 `InMemoryVectorIndex` 接口，未来可平滑替换 |
| 为什么 no_evidence 返回 HTTP 200 而不是错误码？ | "检索不到依据"是业务的正常分支不是故障，用 `answer_type` 字段区分语义，前端不用按异常处理，且降级记录照常入库 |
| 密码怎么存的？ | BCrypt 哈希入库，库中无明文（`DataInitializer` 里 `passwordEncoder.encode`） |
| 答案生成时模型超时怎么办？ | 连接 5 秒、读取 30 秒超时，失败自动重试 1 次（`LlmClient.retryableChat`），仍失败走 `model_unavailable` 降级并入库留痕 |

---

## 六、演示注意事项

1. **文件切换**：6 个文件提前在 IDEA 排好 tab 顺序，讲时 Alt+Tab 切换，不要现场搜索文件——会显得不熟练。
2. **演示保险**：3.3 的"无依据问题"一定要提前试一次，确认当前知识库确实检索不到它（如果老师上传过相关资料就会翻车），必要时换一个更偏门的问题。
3. **演示保险 2**：第二环节的教师上传→审核→解析全流程提前跑通一次；现场若解析慢，提问环节改用已发布文档，不要现场等待。
4. **账号切换**：三个浏览器 Profile 或无痕窗口分别登录三个角色，避免来回退出登录浪费时间。
5. **时间控制**：第三环节 3.2（后端编排）是重点，占代码讲解一半时间；前后端连接部分若被压缩，第 4 步 DevTools 现场抓包是最能砍掉其他步骤、单独保留的环节。
