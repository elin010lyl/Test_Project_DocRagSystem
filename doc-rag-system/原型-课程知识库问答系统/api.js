/* ============================================================
   api.js — API Stub 层（Design Contract §9）
   签名即未来真实接口；全部 async + delay 模拟网络延迟与加载态。
   每支函数标注 HTTP 方法 + 路径，接入后端时按 // TODO 替换实现。
   数据在内存 DB 上变更，刷新后恢复种子状态（原型约定）。
   ============================================================ */
window.API = (() => {
  const delay = (ms) => new Promise((r) => setTimeout(r, ms));
  const clone = (x) => JSON.parse(JSON.stringify(x));
  const pad = (n) => String(n).padStart(2, "0");
  const now = () => {
    const d = new Date();
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`;
  };
  const nextId = (list, prefix) => prefix + (list.length + 1);
  const sessionUser = () => {
    try { return JSON.parse(sessionStorage.getItem("kbqa_user") || "null"); } catch (e) { return null; }
  };
  const userById = (id) => window.DB.users.find((u) => u.id === id) || null;
  const docById = (id) => window.DB.documents.find((d) => d.id === id) || null;
  const fbById = (id) => window.DB.feedbacks.find((f) => f.id === id) || null;

  /* ---------------- 账号 ---------------- */
  // POST /api/auth/login  {username,password} → {user}
  async function login({ username, password }) {
    await delay(500);
    const u = window.DB.users.find((x) => x.username === username && x.password === password);
    if (!u) throw new Error("用户名或密码错误");
    return clone(u);
  }

  // POST /api/auth/register  {username,password,name} → {user}（角色固定学生）
  async function register({ username, password, name }) {
    await delay(600);
    if (!username || !username.trim()) throw new Error("用户名为必填项");
    if (!password) throw new Error("密码为必填项");
    if (password.length < 6) throw new Error("密码长度至少 6 位");
    if (window.DB.users.some((x) => x.username === username)) throw new Error("用户名已存在，请重新输入");
    const u = { id: nextId(window.DB.users, "u"), username, password, name: name && name.trim() ? name.trim() : username, role: "student" };
    window.DB.users.push(u);
    return clone(u);
  }

  /* ---------------- 问答 ---------------- */
  // POST /api/qa/ask  {question} → {type, answer|null, sources[], message|null}
  // 降级演示：问题含“服务不可用”→ model_unavailable；未命中语料 → no_evidence（如“哈夫曼”，对应文档解析失败未入库）。
  const CORPUS = [
    { kw: ["栈和队列", "栈与队列"], answer: "两者都是操作受限的线性表，区别在于操作端：栈仅允许在栈顶一端插入删除，后进先出（LIFO）；队列在一端入队、另一端出队，先进先出（FIFO）。", hits: ["d2:4.1节"] },
    { kw: ["栈", "后进先出", "LIFO"], answer: "栈是一种操作受限的线性表，仅允许在栈顶进行插入与删除，因此元素遵循“后进先出（LIFO）”规则。例如依次入栈 A、B、C，出栈顺序即为 C、B、A。浏览器的前进后退、函数调用栈都利用了这一特性。", hits: ["d2:4.1节", "d2:4.2节 例4-1"] },
    { kw: ["队列", "先进先出", "FIFO"], answer: "队列只允许在一端入队、另一端出队，遵循“先进先出（FIFO）”。典型应用包括任务调度与消息缓冲区、打印任务排队，以及图的广度优先遍历中保存待访问顶点。", hits: ["d2:4.4节"] },
    { kw: ["反转", "逆置"], answer: "原地反转使用三个指针：prev 指向已反转部分的头（初始为空），curr 指向当前结点。每轮先保存 curr 的后继 next，再将 curr 指向 prev，然后 prev、curr 依次后移；curr 为空时 prev 即新的头结点。", hits: ["d1:3.3节 例3-2"] },
    { kw: ["链表"], answer: "链表的结点在存储上不必连续，通过每个结点的指针域指向其后继；插入、删除只需修改指针，但按位序访问必须从头结点开始遍历。", hits: ["d1:3.2节"] },
    { kw: ["顺序表", "线性表"], answer: "顺序表用一段连续的存储单元依次存放元素，可以按位序随机访问，但插入、删除平均要移动约一半元素；这是它与链表最核心的取舍差异。", hits: ["d1:3.1节", "d1:3.2节"] },
    { kw: ["深度优先", "广度优先", "图的遍历", "遍历"], answer: "深度优先遍历（DFS）沿一条路径访问到底再回溯，可用递归或栈实现；广度优先遍历（BFS）按层扩展，借助队列依次访问邻接点。两者都需标记已访问顶点避免重复。", hits: ["d7:6.2节", "d7:6.3节"] },
    { kw: ["时间复杂度", "大O", "大 O"], answer: "时间复杂度用大 O 记号描述基本操作执行次数随问题规模 n 增长的量级，只保留最高阶项并忽略系数，如 O(n)、O(n log n)、O(n²)。它刻画增长趋势而非精确耗时。", hits: ["d1:2.3节"] }
  ];
  const SNIPPETS = {
    "d2:4.1节": "栈限定仅在表尾（栈顶）进行插入和删除操作，具有后进先出（LIFO）的特性。",
    "d2:4.2节 例4-1": "依次将 A、B、C 三个元素入栈后连续出栈，输出序列为 C、B、A。",
    "d2:4.4节": "队列的先进先出特性使“先到的元素先被处理”，常用于按顺序调度任务。",
    "d1:3.1节": "顺序表以连续存储单元依次存放线性表的元素，逻辑相邻则物理相邻。",
    "d1:3.2节": "单链表的结点在内存中不必连续，通过每个结点的指针域指向其后继结点。",
    "d1:3.3节 例3-2": "借助 prev、curr、next 三个指针逐个翻转结点指针方向，完成单链表的原地反转。",
    "d1:2.3节": "大 O 记号只保留执行次数表达式中增长最快的项并忽略系数，用来刻画算法随规模增长的趋势。",
    "d7:6.2节": "深度优先遍历类似树的先序遍历：访问顶点后递归访问其未访问的邻接点，可用栈保存回溯路径。",
    "d7:6.3节": "广度优先遍历从起点开始按层次向外扩展，需借助一个队列保存待访问的邻接顶点。"
  };
  function buildSources(keys) {
    return keys.map((k) => {
      const [docId, location] = k.split(":");
      const doc = docById(docId);
      return { docId, docTitle: doc ? doc.title : "", location, snippet: SNIPPETS[k] || "" };
    });
  }
  async function askQuestion({ question }) {
    await delay(1400);
    if (!question || !question.trim()) throw new Error("问题不能为空，请输入问题内容");
    const q = question.trim();
    const me = sessionUser();
    let rec;
    if (/服务不可用|降级/.test(q)) {
      rec = { id: nextId(window.DB.qaRecords, "r"), studentId: me.id, type: "model_unavailable", question: q, answer: null, sources: [], feedbackId: null, askedAt: now() };
      window.DB.qaRecords.push(rec);
      return { recordId: rec.id, type: "model_unavailable", answer: null, sources: [], message: "回答服务暂不可用，请稍后重试。文档管理、问答记录、反馈等功能不受影响。" };
    }
    const hit = CORPUS.find((c) => c.kw.some((k) => q.includes(k)));
    if (!hit) {
      rec = { id: nextId(window.DB.qaRecords, "r"), studentId: me.id, type: "no_evidence", question: q, answer: null, sources: [], feedbackId: null, askedAt: now() };
      window.DB.qaRecords.push(rec);
      return { recordId: rec.id, type: "no_evidence", answer: null, sources: [], message: "知识库中没有找到相关依据，暂不生成回答。请尝试换一种问法，或等待教师补充相关资料。" };
    }
    const sources = buildSources(hit.hits.slice(0, 2));
    rec = { id: nextId(window.DB.qaRecords, "r"), studentId: me.id, type: "normal", question: q, answer: hit.answer, sources, feedbackId: null, askedAt: now() };
    window.DB.qaRecords.push(rec);
    return { recordId: rec.id, type: "normal", answer: hit.answer, sources, message: null };
  }

  // GET /api/records/my?keyword=&from=&to=&type= → 学生本人记录
  async function fetchMyRecords(filter = {}) {
    await delay(450);
    return enrichRecords(window.DB.qaRecords.filter((r) => r.studentId === sessionUser().id), filter);
  }

  // GET /api/records/all?keyword=&from=&to=&type= → 全部记录（教师/管理员，只读）
  async function fetchAllRecords(filter = {}) {
    await delay(450);
    return enrichRecords(window.DB.qaRecords, filter);
  }

  function enrichRecords(list, filter = {}) {
    let out = clone(list).sort((a, b) => (a.askedAt < b.askedAt ? 1 : -1));
    if (filter.keyword) {
      const k = filter.keyword.trim();
      out = out.filter((r) => r.question.includes(k) || (r.answer || "").includes(k));
    }
    if (filter.type && filter.type !== "all") out = out.filter((r) => r.type === filter.type);
    if (filter.from) out = out.filter((r) => r.askedAt.slice(0, 10) >= filter.from);
    if (filter.to) out = out.filter((r) => r.askedAt.slice(0, 10) <= filter.to);
    return out.map((r) => {
      const fb = r.feedbackId ? fbById(r.feedbackId) : null;
      return Object.assign(r, {
        studentName: (userById(r.studentId) || {}).name || "未知",
        feedback: fb ? Object.assign(clone(fb), { studentName: (userById(fb.studentId) || {}).name }) : null
      });
    });
  }

  /* ---------------- 文档（教师侧） ---------------- */
  // GET /api/documents/my → 教师本人文档
  async function fetchMyDocuments() {
    await delay(420);
    return clone(window.DB.documents.filter((d) => d.uploaderId === sessionUser().id))
      .sort((a, b) => (a.createdAt < b.createdAt ? 1 : -1));
  }

  // POST /api/documents  {title, fileName, format, sizeMB} → {document}（保存为草稿）
  async function uploadDocument({ title, fileName, sizeMB }) {
    await delay(700);
    if (!title || !title.trim()) throw new Error("文档标题为必填项");
    if (!fileName) throw new Error("请选择要上传的文件");
    const ext = fileName.split(".").pop().toLowerCase();
    if (!["docx", "md", "pptx"].includes(ext)) throw new Error("不支持的文件格式 ." + ext + "：首批仅支持 .docx/.md，补充支持 .pptx，.pdf 本期不支持");
    if (sizeMB > 20) throw new Error("文件超过大小上限：单份不能超过 20MB（当前约 " + sizeMB.toFixed(1) + "MB）");
    const doc = {
      id: nextId(window.DB.documents, "d"), title: title.trim(), fileName, format: ext,
      sizeMB: Math.round(sizeMB * 10) / 10, uploaderId: sessionUser().id, status: "draft", deleted: false,
      rejectReason: null, failReason: null, excerpt: "（新上传文档，解析后生成内容摘要）",
      createdAt: now(), submittedAt: null, publishedAt: null, lastAction: null
    };
    window.DB.documents.push(doc);
    return clone(doc);
  }

  // POST /api/documents/{id}/submit  草稿 → 待审核（限本人）
  async function submitForReview(docId) {
    await delay(500);
    const doc = docById(docId);
    const me = sessionUser();
    if (!doc || doc.deleted) throw new Error("文档不存在或已删除");
    if (me.role !== "teacher" || doc.uploaderId !== me.id) throw new Error("无权限操作他人文档");
    if (doc.status !== "draft") throw new Error("该文档当前状态不允许提交审核（不能重复提交审核）");
    doc.status = "pending";
    doc.submittedAt = now();
    doc.lastAction = { action: "提交审核", by: me.id, at: now() };
    return clone(doc);
  }

  // POST /api/documents/{id}/resubmit  已驳回 → 待审核（新版本覆盖旧版本）
  async function resubmitDocument(docId, { title, fileName, sizeMB }) {
    await delay(700);
    const doc = docById(docId);
    const me = sessionUser();
    if (!doc || doc.deleted) throw new Error("文档不存在或已删除");
    if (me.role !== "teacher" || doc.uploaderId !== me.id) throw new Error("无权限操作他人文档");
    if (doc.status !== "rejected") throw new Error("仅“已驳回”状态的文档可以修改重传");
    if (!title || !title.trim()) throw new Error("文档标题为必填项");
    if (!fileName) throw new Error("请选择修改后的文件（新版本将覆盖旧版本）");
    const ext = fileName.split(".").pop().toLowerCase();
    if (!["docx", "md", "pptx"].includes(ext)) throw new Error("不支持的文件格式 ." + ext + "：仅支持 .docx/.md/.pptx");
    if (sizeMB > 20) throw new Error("文件超过大小上限：单份不能超过 20MB");
    doc.title = title.trim(); doc.fileName = fileName; doc.format = ext;
    doc.sizeMB = Math.round(sizeMB * 10) / 10;
    doc.status = "pending"; doc.submittedAt = now();
    doc.lastAction = { action: "修改后重新提交", by: me.id, at: now() };
    return clone(doc); // rejectReason 按需求保留可查
  }

  /* ---------------- 文档（管理员侧） ---------------- */
  // GET /api/documents/all → 全部文档
  async function fetchAllDocuments() {
    await delay(420);
    return clone(window.DB.documents).sort((a, b) => (a.createdAt < b.createdAt ? 1 : -1))
      .map((d) => Object.assign(d, { uploaderName: (userById(d.uploaderId) || {}).name || "未知" }));
  }

  // GET /api/reviews/pending → 待审核列表
  async function fetchPendingReviews() {
    await delay(420);
    return clone(window.DB.documents.filter((d) => d.status === "pending" && !d.deleted))
      .sort((a, b) => (a.submittedAt < b.submittedAt ? 1 : -1))
      .map((d) => Object.assign(d, { uploaderName: (userById(d.uploaderId) || {}).name || "未知" }));
  }

  // POST /api/reviews/{docId}  {approve:boolean, reason?}（并发时仅第一个成功）
  async function reviewDocument(docId, { approve, reason }) {
    await delay(650);
    const doc = docById(docId);
    const me = sessionUser();
    if (!doc || doc.deleted) throw new Error("文档不存在或已删除");
    if (me.role !== "admin") throw new Error("仅管理员可以审核文档");
    if (doc.uploaderId === me.id) throw new Error("不能审核本人上传的文档");
    if (doc.status !== "pending") throw new Error("该文档已被处理"); // BR-文档-06 并发仅第一个成功
    if (approve) {
      doc.status = "parsing";
      doc.lastAction = { action: "审核通过，开始解析", by: me.id, at: now() };
      // 模拟异步解析：成功后自动发布（原型演示）
      setTimeout(() => {
        const d = docById(docId);
        if (d && d.status === "parsing") {
          d.status = "published"; d.publishedAt = now();
          d.lastAction = { action: "解析成功并发布", by: "system", at: now() };
          document.dispatchEvent(new CustomEvent("doc-updated", { detail: d.id }));
        }
      }, 3200);
    } else {
      if (!reason || !reason.trim()) throw new Error("驳回原因必填，请填写原因");
      doc.status = "rejected";
      doc.rejectReason = reason.trim();
      doc.lastAction = { action: "审核驳回", by: me.id, at: now() };
    }
    return clone(doc);
  }

  // POST /api/documents/{id}/offline  已发布 → 已下架
  async function offlineDocument(docId) {
    await delay(500);
    const doc = docById(docId);
    const me = sessionUser();
    if (!doc || doc.deleted) throw new Error("文档不存在或已删除");
    if (me.role !== "admin") throw new Error("仅管理员可以下架文档");
    if (doc.status !== "published") throw new Error("仅“已发布”状态的文档可以下架");
    doc.status = "offline";
    doc.lastAction = { action: "下架", by: me.id, at: now() };
    return clone(doc);
  }

  // POST /api/documents/{id}/republish  已下架 → 解析中（成功后恢复已发布）
  async function republishDocument(docId) {
    await delay(500);
    const doc = docById(docId);
    const me = sessionUser();
    if (!doc || doc.deleted) throw new Error("文档不存在或已删除");
    if (me.role !== "admin") throw new Error("仅管理员可以重新上架文档");
    if (doc.status !== "offline") throw new Error("仅“已下架”状态的文档可以重新上架");
    doc.status = "parsing";
    doc.lastAction = { action: "重新上架，开始解析", by: me.id, at: now() };
    setTimeout(() => {
      const d = docById(docId);
      if (d && d.status === "parsing") {
        d.status = "published"; d.publishedAt = now();
        d.lastAction = { action: "解析成功并发布", by: "system", at: now() };
        document.dispatchEvent(new CustomEvent("doc-updated", { detail: d.id }));
      }
    }, 3200);
    return clone(doc);
  }

  // POST /api/documents/{id}/retry-parse  解析失败 → 解析中（仅管理员）
  async function retryParse(docId) {
    await delay(500);
    const doc = docById(docId);
    const me = sessionUser();
    if (!doc || doc.deleted) throw new Error("文档不存在或已删除");
    if (me.role !== "admin") throw new Error("仅管理员可以重试解析");
    if (doc.status !== "parse_failed") throw new Error("仅“解析失败”状态的文档可以重试解析");
    doc.status = "parsing"; doc.failReason = null;
    doc.lastAction = { action: "重试解析", by: me.id, at: now() };
    setTimeout(() => {
      const d = docById(docId);
      if (d && d.status === "parsing") {
        d.status = "published"; d.publishedAt = now();
        d.lastAction = { action: "解析成功并发布", by: "system", at: now() };
        document.dispatchEvent(new CustomEvent("doc-updated", { detail: d.id }));
      }
    }, 3200);
    return clone(doc);
  }

  // POST /api/documents/{id}/delete  逻辑删除（各状态均可，删除后不可再操作）
  async function deleteDocument(docId) {
    await delay(500);
    const doc = docById(docId);
    const me = sessionUser();
    if (!doc) throw new Error("文档不存在");
    if (me.role !== "admin") throw new Error("仅管理员可以删除文档");
    if (doc.deleted) throw new Error("该文档已删除，不可再执行任何操作");
    doc.deleted = true;
    doc.lastAction = { action: "逻辑删除", by: me.id, at: now() };
    return clone(doc);
  }

  /* ---------------- 反馈 ---------------- */
  // POST /api/feedbacks  {qaRecordId, type, comment?}（同一回答限一条）
  async function submitFeedback({ qaRecordId, type, comment }) {
    await delay(550);
    const rec = window.DB.qaRecords.find((r) => r.id === qaRecordId);
    const me = sessionUser();
    if (!rec) throw new Error("问答记录不存在");
    if (rec.studentId !== me.id) throw new Error("只能对本人问答记录提交反馈");
    if (type !== "useful" && type !== "useless") throw new Error("请先选择反馈类型（有用/没用）");
    if (rec.feedbackId) throw new Error("该回答已提交过反馈：同一回答限提交一条反馈");
    const fb = {
      id: nextId(window.DB.feedbacks, "f"), qaRecordId, studentId: me.id, type,
      comment: comment && comment.trim() ? comment.trim() : null, createdAt: now(),
      reviewStatus: "pending", reviewedBy: null, reviewedAt: null
    };
    window.DB.feedbacks.push(fb);
    rec.feedbackId = fb.id;
    return clone(fb);
  }

  // GET /api/feedbacks/all → 全部反馈（含关联问答摘要）
  async function fetchAllFeedbacks() {
    await delay(450);
    return clone(window.DB.feedbacks).sort((a, b) => (a.createdAt < b.createdAt ? 1 : -1)).map((f) => {
      const rec = window.DB.qaRecords.find((r) => r.id === f.qaRecordId) || {};
      return Object.assign(f, {
        studentName: (userById(f.studentId) || {}).name || "未知",
        reviewerName: f.reviewedBy ? ((userById(f.reviewedBy) || {}).name || "未知") : null,
        question: rec.question || "", recordType: rec.type || "normal"
      });
    });
  }

  // POST /api/feedbacks/{id}/review  {result: confirmed|ignored}（仅管理员）
  async function reviewFeedback({ feedbackId, result }) {
    await delay(450);
    const fb = fbById(feedbackId);
    const me = sessionUser();
    if (!fb) throw new Error("反馈不存在");
    if (me.role !== "admin") throw new Error("仅管理员可以复核反馈");
    if (result !== "confirmed" && result !== "ignored") throw new Error("无效的复核结果");
    fb.reviewStatus = result;
    fb.reviewedBy = me.id;
    fb.reviewedAt = now();
    return clone(fb);
  }

  return {
    login, register, askQuestion,
    fetchMyRecords, fetchAllRecords,
    fetchMyDocuments, uploadDocument, submitForReview, resubmitDocument,
    fetchAllDocuments, fetchPendingReviews, reviewDocument,
    offlineDocument, republishDocument, retryParse, deleteDocument,
    submitFeedback, fetchAllFeedbacks, reviewFeedback
  };
})();
