/* ============================================================
   mock.js — 单一数据源（Design Contract §8）
   全部页面只经 window.DB / window.API 读取，禁止页面私造数据。
   数据为演示用模拟数据，刷新后恢复初始种子状态。
   ============================================================ */
window.DB = {
  users: [
    { id: "u1", username: "student1", password: "123456", name: "林晓", role: "student" },
    { id: "u2", username: "student2", password: "123456", name: "陈晨", role: "student" },
    { id: "u3", username: "teacher1", password: "123456", name: "王慧", role: "teacher" },
    { id: "u4", username: "admin1",   password: "123456", name: "赵敏", role: "admin" }
  ],

  /* status: draft|pending|parsing|published|rejected|parse_failed|offline；deleted 为逻辑删除标记 */
  documents: [
    {
      id: "d1", title: "数据结构 第3章 线性表（讲义）", fileName: "第3章-线性表.docx", format: "docx", sizeMB: 3.2,
      uploaderId: "u3", status: "published", deleted: false, rejectReason: null, failReason: null,
      excerpt: "线性表是最常用的线性结构：顺序表采用连续存储、支持随机访问；链表通过指针链接结点、便于插入删除。",
      createdAt: "2026-10-11 09:20", submittedAt: "2026-10-11 10:02", publishedAt: "2026-10-11 10:18",
      lastAction: { action: "审核通过并发布", by: "u4", at: "2026-10-11 10:05" }
    },
    {
      id: "d2", title: "数据结构 第4章 栈与队列（讲义）", fileName: "第4章-栈与队列.md", format: "md", sizeMB: 0.4,
      uploaderId: "u3", status: "published", deleted: false, rejectReason: null, failReason: null,
      excerpt: "栈遵循后进先出（LIFO），队列遵循先进先出（FIFO）；本章给出定义、出入栈/出入队规则与典型应用。",
      createdAt: "2026-10-12 14:05", submittedAt: "2026-10-12 14:30", publishedAt: "2026-10-12 14:46",
      lastAction: { action: "审核通过并发布", by: "u4", at: "2026-10-12 14:33" }
    },
    {
      id: "d3", title: "实验二 栈与队列应用（实验指导书）", fileName: "实验二-指导书.docx", format: "docx", sizeMB: 1.1,
      uploaderId: "u3", status: "parsing", deleted: false, rejectReason: null, failReason: null,
      excerpt: "本实验要求用栈实现表达式求值、用队列模拟打印任务调度，并提交实验报告。",
      createdAt: "2026-10-21 09:00", submittedAt: "2026-10-21 09:15", publishedAt: null,
      lastAction: { action: "审核通过，开始解析", by: "u4", at: "2026-10-21 09:20" }
    },
    {
      id: "d4", title: "课程考核与成绩说明", fileName: "课程考核说明.docx", format: "docx", sizeMB: 0.6,
      uploaderId: "u3", status: "pending", deleted: false, rejectReason: null, failReason: null,
      excerpt: "平时成绩占 40%（作业与实验），期末闭卷考试占 60%；缓考与补考安排以教务处通知为准。",
      createdAt: "2026-10-22 16:40", submittedAt: "2026-10-22 16:52", publishedAt: null,
      lastAction: { action: "提交审核", by: "u3", at: "2026-10-22 16:52" }
    },
    {
      id: "d5", title: "第5章 树与二叉树（讲义）", fileName: "第5章-树与二叉树.pptx", format: "pptx", sizeMB: 8.4,
      uploaderId: "u3", status: "rejected", deleted: false,
      rejectReason: "PPT 文本提取后缺少章节层级结构，请补充目录与标题层级后重新提交。",
      failReason: null, excerpt: "二叉树的定义与性质、遍历方式、哈夫曼树构造及应用。",
      createdAt: "2026-10-14 10:10", submittedAt: "2026-10-14 10:22", publishedAt: null,
      lastAction: { action: "审核驳回", by: "u4", at: "2026-10-14 15:40" }
    },
    {
      id: "d6", title: "哈夫曼编码补充材料", fileName: "哈夫曼编码补充.md", format: "md", sizeMB: 0.2,
      uploaderId: "u3", status: "parse_failed", deleted: false, rejectReason: null,
      failReason: "文件编码异常（非 UTF-8），文本提取失败。",
      excerpt: "哈夫曼树的构造步骤与编码示例，含前缀编码无歧义性说明。",
      createdAt: "2026-10-18 11:30", submittedAt: "2026-10-18 11:41", publishedAt: null,
      lastAction: { action: "解析失败", by: "system", at: "2026-10-18 11:44" }
    },
    {
      id: "d7", title: "数据结构 第6章 图与遍历（讲义）", fileName: "第6章-图与遍历.docx", format: "docx", sizeMB: 4.6,
      uploaderId: "u3", status: "offline", deleted: false, rejectReason: null, failReason: null,
      excerpt: "图的存储结构（邻接矩阵/邻接表）、深度优先与广度优先遍历及其实现。",
      createdAt: "2026-10-09 08:50", submittedAt: "2026-10-09 09:05", publishedAt: "2026-10-09 09:26",
      lastAction: { action: "下架", by: "u4", at: "2026-10-20 17:10" }
    },
    {
      id: "d8", title: "旧版教学大纲（2025 级）", fileName: "旧版教学大纲2025.docx", format: "docx", sizeMB: 0.9,
      uploaderId: "u3", status: "published", deleted: true, rejectReason: null, failReason: null,
      excerpt: "2025 级《数据结构》教学大纲，已被 2026 级大纲取代。",
      createdAt: "2026-09-28 10:00", submittedAt: "2026-09-28 10:12", publishedAt: "2026-09-28 10:30",
      lastAction: { action: "逻辑删除", by: "u4", at: "2026-10-16 09:18" }
    },
    {
      id: "d9", title: "树的应用案例集（草稿）", fileName: "树的应用案例集.docx", format: "docx", sizeMB: 2.3,
      uploaderId: "u3", status: "draft", deleted: false, rejectReason: null, failReason: null,
      excerpt: "收集并整理树结构在文件系统、表达式解析中的典型应用案例。",
      createdAt: "2026-10-23 19:26", submittedAt: null, publishedAt: null, lastAction: null
    },
    {
      id: "d10", title: "期末答疑安排（管理员上传）", fileName: "期末答疑安排.md", format: "md", sizeMB: 0.1,
      uploaderId: "u4", status: "pending", deleted: false, rejectReason: null, failReason: null,
      excerpt: "第 16 周答疑时间与地点安排，用于测试“管理员不能自审”规则。",
      createdAt: "2026-10-23 15:02", submittedAt: "2026-10-23 15:06", publishedAt: null,
      lastAction: { action: "提交审核", by: "u4", at: "2026-10-23 15:06" }
    }
  ],

  /* type: normal（带答案与来源）| no_evidence（检索为空）| model_unavailable（模型不可用） */
  qaRecords: [
    {
      id: "r1", studentId: "u1", type: "normal", feedbackId: "f1", askedAt: "2026-10-15 20:12",
      question: "什么是栈的后进先出（LIFO）？能举个例子吗？",
      answer: "栈是一种操作受限的线性表，仅允许在栈顶进行插入与删除，因此元素遵循“后进先出（LIFO）”规则。例如依次入栈 A、B、C，出栈顺序即为 C、B、A。浏览器的前进后退、函数调用栈都利用了这一特性。",
      sources: [
        { docId: "d2", docTitle: "数据结构 第4章 栈与队列（讲义）", location: "4.1节", snippet: "栈限定仅在表尾（栈顶）进行插入和删除操作，因此最后入栈的元素最先出栈，具有后进先出（LIFO）的特性。" },
        { docId: "d2", docTitle: "数据结构 第4章 栈与队列（讲义）", location: "4.2节 例4-1", snippet: "依次将 A、B、C 三个元素入栈后连续出栈，输出序列为 C、B、A。" }
      ]
    },
    {
      id: "r2", studentId: "u1", type: "normal", feedbackId: "f2", askedAt: "2026-10-16 21:05",
      question: "如何用队列实现图的广度优先遍历？",
      answer: "广度优先遍历（BFS）借助队列按层扩展：先将起点入队并标记已访问；每轮从队首取出一个顶点访问，再将其所有未访问的邻接点依次入队；重复直到队列为空，即得到按层次扩展的遍历序列。",
      sources: [
        { docId: "d2", docTitle: "数据结构 第4章 栈与队列（讲义）", location: "4.4节", snippet: "队列的先进先出特性使“先到的元素先被处理”，常用于按顺序调度任务。" },
        { docId: "d7", docTitle: "数据结构 第6章 图与遍历（讲义）", location: "6.3节", snippet: "广度优先遍历从起点开始按层次向外扩展，需借助一个队列保存待访问的邻接顶点。" }
      ]
    },
    {
      id: "r3", studentId: "u2", type: "normal", feedbackId: "f3", askedAt: "2026-10-17 14:41",
      question: "顺序表和链表在存储结构上有什么区别？",
      answer: "顺序表用一段连续的存储单元依次存放元素，可以按位序随机访问，但插入、删除平均要移动约一半元素；链表的结点在存储上不必连续，通过指针链接，插入、删除只需修改指针，但访问第 i 个元素必须从头开始遍历。",
      sources: [
        { docId: "d1", docTitle: "数据结构 第3章 线性表（讲义）", location: "3.1节", snippet: "顺序表以连续存储单元依次存放线性表的元素，逻辑相邻则物理相邻。" },
        { docId: "d1", docTitle: "数据结构 第3章 线性表（讲义）", location: "3.2节", snippet: "单链表的结点在内存中不必连续，通过每个结点的指针域指向其后继结点。" }
      ]
    },
    {
      id: "r4", studentId: "u1", type: "no_evidence", feedbackId: null, askedAt: "2026-10-18 10:22",
      question: "这门课的成绩组成和考核方式是什么？",
      answer: null, sources: []
    },
    {
      id: "r5", studentId: "u2", type: "model_unavailable", feedbackId: null, askedAt: "2026-10-19 09:57",
      question: "二叉树有哪几种遍历方式？",
      answer: null, sources: []
    },
    {
      id: "r6", studentId: "u1", type: "normal", feedbackId: "f6", askedAt: "2026-10-19 16:30",
      question: "队列有哪些典型应用场景？",
      answer: "队列只允许在一端入队、另一端出队，遵循“先进先出（FIFO）”。典型应用包括任务调度与消息缓冲区、打印任务排队，以及图的广度优先遍历中保存待访问顶点。",
      sources: [
        { docId: "d2", docTitle: "数据结构 第4章 栈与队列（讲义）", location: "4.4节", snippet: "队列的先进先出特性使“先到的元素先被处理”，常用于按顺序调度任务。" }
      ]
    },
    {
      id: "r7", studentId: "u2", type: "normal", feedbackId: "f7", askedAt: "2026-10-20 11:14",
      question: "图的深度优先遍历是怎么实现的？",
      answer: "深度优先遍历（DFS）从某顶点出发，沿一条路径一直访问未被访问的邻接顶点，走到尽头后回溯到上一个仍有未访问邻接点的顶点继续，可用递归或显式栈实现。每个顶点访问一次，时间复杂度与存储结构相关。",
      sources: [
        { docId: "d7", docTitle: "数据结构 第6章 图与遍历（讲义）", location: "6.2节", snippet: "深度优先遍历类似树的先序遍历：访问顶点后递归访问其未访问的邻接点，可用栈保存回溯路径。" }
      ]
    },
    {
      id: "r8", studentId: "u1", type: "no_evidence", feedbackId: null, askedAt: "2026-10-20 19:03",
      question: "老师推荐哪些课后参考书？",
      answer: null, sources: []
    },
    {
      id: "r9", studentId: "u2", type: "normal", feedbackId: null, askedAt: "2026-10-21 22:47",
      question: "栈和队列的主要区别是什么？",
      answer: "两者都是操作受限的线性表，区别在于操作端：栈仅允许在栈顶一端操作，后进先出（LIFO）；队列在一端入队、另一端出队，先进先出（FIFO）。",
      sources: [
        { docId: "d2", docTitle: "数据结构 第4章 栈与队列（讲义）", location: "4.1节", snippet: "栈限定仅在表尾（栈顶）进行插入和删除操作，具有后进先出（LIFO）的特性。" }
      ]
    },
    {
      id: "r10", studentId: "u1", type: "normal", feedbackId: "f10", askedAt: "2026-10-22 13:29",
      question: "单链表如何原地反转？",
      answer: "原地反转使用三个指针：prev 指向已反转部分的头（初始为空），curr 指向当前结点。每轮先保存 curr 的后继 next，再将 curr 指向 prev，然后 prev、curr 依次后移；curr 为空时 prev 即新的头结点。",
      sources: [
        { docId: "d1", docTitle: "数据结构 第3章 线性表（讲义）", location: "3.3节 例3-2", snippet: "借助 prev、curr、next 三个指针逐个翻转结点指针方向，完成单链表的原地反转。" }
      ]
    },
    {
      id: "r11", studentId: "u2", type: "normal", feedbackId: null, askedAt: "2026-10-23 10:08",
      question: "什么是时间复杂度？大 O 怎么理解？",
      answer: "时间复杂度用大 O 记号描述基本操作执行次数随问题规模 n 增长的量级，只保留最高阶项并忽略系数：如 O(n)、O(n log n)、O(n²)。它刻画增长趋势而非精确耗时，用于比较算法随规模变化的代价。",
      sources: [
        { docId: "d1", docTitle: "数据结构 第3章 线性表（讲义）", location: "2.3节", snippet: "大 O 记号只保留执行次数表达式中增长最快的项并忽略系数，用来刻画算法随规模增长的趋势。" }
      ]
    },
    {
      id: "r12", studentId: "u1", type: "no_evidence", feedbackId: null, askedAt: "2026-10-23 20:35",
      question: "申请缓考需要提交什么材料？",
      answer: null, sources: []
    }
  ],

  /* reviewStatus: pending 待复核 | confirmed 已确认 | ignored 已忽略 */
  feedbacks: [
    { id: "f1", qaRecordId: "r1", studentId: "u1", type: "useful", comment: "来源定位很清楚，直接翻到了讲义对应小节。", createdAt: "2026-10-15 20:20", reviewStatus: "confirmed", reviewedBy: "u4", reviewedAt: "2026-10-20 10:02" },
    { id: "f2", qaRecordId: "r2", studentId: "u1", type: "useless", comment: "第二个来源的位置对不上讲义内容。", createdAt: "2026-10-16 21:12", reviewStatus: "pending", reviewedBy: null, reviewedAt: null },
    { id: "f3", qaRecordId: "r3", studentId: "u2", type: "useful", comment: null, createdAt: "2026-10-17 14:50", reviewStatus: "pending", reviewedBy: null, reviewedAt: null },
    { id: "f6", qaRecordId: "r6", studentId: "u1", type: "useful", comment: null, createdAt: "2026-10-19 16:36", reviewStatus: "confirmed", reviewedBy: "u4", reviewedAt: "2026-10-21 09:40" },
    { id: "f7", qaRecordId: "r7", studentId: "u2", type: "useful", comment: "回答和讲义 6.2 节一致。", createdAt: "2026-10-20 11:22", reviewStatus: "pending", reviewedBy: null, reviewedAt: null },
    { id: "f10", qaRecordId: "r10", studentId: "u1", type: "useless", comment: "反转步骤少了一步，不完整。", createdAt: "2026-10-22 13:40", reviewStatus: "ignored", reviewedBy: "u4", reviewedAt: "2026-10-22 18:05" }
  ]
};
