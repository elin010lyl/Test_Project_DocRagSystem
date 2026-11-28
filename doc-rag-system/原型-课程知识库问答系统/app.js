/* ============================================================
   app.js — 共享运行时（Design Contract §9）
   会话守卫 / 状态映射 / Toast / 弹窗 / 图标 / 工具函数
   ============================================================ */
window.App = (() => {
  const USER_KEY = "kbqa_user";
  const HOME = { student: "student-ask.html", teacher: "teacher-docs.html", admin: "admin-review.html" };
  const ROLE_NAME = { student: "学生", teacher: "教师", admin: "管理员" };

  const STATUS_META = {
    draft:        { label: "草稿",     cls: "tag-draft" },
    pending:      { label: "待审核",   cls: "tag-pending" },
    parsing:      { label: "解析中",   cls: "tag-parsing", pulse: true },
    published:    { label: "已发布",   cls: "tag-published" },
    rejected:     { label: "已驳回",   cls: "tag-rejected" },
    parse_failed: { label: "解析失败", cls: "tag-failed" },
    offline:      { label: "已下架",   cls: "tag-offline" }
  };
  const TYPE_META = {
    normal:           { label: "正常回答",   cls: "tag-published" },
    no_evidence:      { label: "无依据提示", cls: "tag-offline" },
    model_unavailable:{ label: "服务不可用", cls: "tag-failed" }
  };
  const FEEDBACK_META = {
    useful:  { label: "有用", cls: "tag-useful" },
    useless: { label: "没用", cls: "tag-useless" }
  };
  const REVIEW_META = {
    pending:   { label: "待复核", cls: "tag-review-pending" },
    confirmed: { label: "已确认", cls: "tag-review-confirmed" },
    ignored:   { label: "已忽略", cls: "tag-review-ignored" }
  };

  /* 图标（与 Design Contract §6 同源，供动态渲染使用） */
  const ICONS = {
    "book-open": '<path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/><path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/>',
    "help-circle": '<circle cx="12" cy="12" r="10"/><path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3"/><line x1="12" y1="17" x2="12.01" y2="17"/>',
    "history": '<circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/>',
    "file-text": '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/><polyline points="10 9 9 9 8 9"/>',
    "clipboard-check": '<rect x="8" y="2" width="8" height="4" rx="1" ry="1"/><path d="M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2"/><path d="m9 14 2 2 4-4"/>',
    "database": '<ellipse cx="12" cy="5" rx="9" ry="3"/><path d="M21 12c0 1.66-4 3-9 3s-9-1.34-9-3"/><path d="M3 5v14c0 1.66 4 3 9 3s9-1.34 9-3V5"/>',
    "message-square-text": '<path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/><line x1="7" y1="9" x2="17" y2="9"/><line x1="7" y1="13" x2="13" y2="13"/>',
    "log-out": '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" y1="12" x2="9" y2="12"/>',
    "log-in": '<path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4"/><polyline points="10 17 15 12 10 7"/><line x1="15" y1="12" x2="3" y2="12"/>',
    "user-plus": '<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><line x1="19" y1="8" x2="19" y2="14"/><line x1="22" y1="11" x2="16" y2="11"/>',
    "send": '<path d="m22 2-7 20-4-9-9-4z"/><path d="M22 2 11 13"/>',
    "search": '<circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>',
    "thumbs-up": '<path d="M7 10v12"/><path d="M15 5.88 14 10h5.83a2 2 0 0 1 1.92 2.56l-2.33 8A2 2 0 0 1 17.5 22H4a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h2.76a2 2 0 0 0 1.79-1.11L12 2a3.13 3.13 0 0 1 3 3.88Z"/>',
    "thumbs-down": '<path d="M17 14V2"/><path d="M9 18.12 10 14H4.17a2 2 0 0 1-1.92-2.56l2.33-8A2 2 0 0 1 6.5 2H20a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-2.76a2 2 0 0 0-1.79 1.11L12 22a3.13 3.13 0 0 1-3-3.88Z"/>',
    "check-circle": '<path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/>',
    "x-circle": '<circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/>',
    "alert-triangle": '<path d="m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/>',
    "archive": '<rect x="2" y="3" width="20" height="5" rx="1"/><path d="M4 8v11a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8"/><path d="M10 12h4"/>',
    "undo-2": '<path d="M9 14 4 9l5-5"/><path d="M4 9h10.5a5.5 5.5 0 0 1 5.5 5.5v0a5.5 5.5 0 0 1-5.5 5.5H11"/>',
    "rotate-cw": '<path d="M21 12a9 9 0 1 1-9-9c2.52 0 4.93 1 6.74 2.74L21 8"/><path d="M21 3v5h-5"/>',
    "trash-2": '<path d="M3 6h18"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6"/><path d="M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/><line x1="10" y1="11" x2="10" y2="17"/><line x1="14" y1="11" x2="14" y2="17"/>',
    "eye": '<path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>',
    "file-up": '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/>',
    "plus": '<line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>',
    "x": '<line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>',
    "link-2": '<path d="M9 17H7A5 5 0 0 1 7 7h2"/><path d="M15 7h2a5 5 0 1 1 0 10h-2"/><line x1="8" y1="12" x2="16" y2="12"/>',
    "info": '<circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/>',
    "shield-check": '<path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z"/><path d="m9 12 2 2 4-4"/>',
    "sparkles": '<path d="m12 3-1.912 5.813a2 2 0 0 1-1.275 1.275L3 12l5.813 1.912a2 2 0 0 1 1.275 1.275L12 21l1.912-5.813a2 2 0 0 1 1.275-1.275L21 12l-5.813-1.912a2 2 0 0 1-1.275-1.275L12 3Z"/>',
    "filter": '<polygon points="22 3 2 3 10 12.46 10 19 14 21 14 12.46 22 3"/>',
    "quote": '<path d="M3 21c3 0 7-1 7-8V5c0-1.25-.756-2.017-2-2H4c-1.25 0-2 .75-2 1.972V11c0 1.25.75 2 2 2 1 0 1 0 1 1v1c0 1-1 2-2 2s-1 .008-1 1.031V20c0 1 0 1 1 1z"/><path d="M15 21c3 0 7-1 7-8V5c0-1.25-.757-2.017-2-2h-4c-1.25 0-2 .75-2 1.972V11c0 1.25.75 2 2 2h.75c0 2.25.25 4-2.75 4v3c0 1 0 1 1 1z"/>',
    "chevron-right": '<polyline points="9 18 15 12 9 6"/>'
  };

  /* ---------- 会话 ---------- */
  function getUser() {
    try { return JSON.parse(sessionStorage.getItem(USER_KEY) || "null"); } catch (e) { return null; }
  }
  function saveUser(u) { sessionStorage.setItem(USER_KEY, JSON.stringify(u)); }
  function logout() { sessionStorage.removeItem(USER_KEY); location.href = "index.html"; }
  function requireAuth(role) {
    const u = getUser();
    if (!u) { location.replace("index.html"); throw new Error("未登录"); }
    if (role && u.role !== role) { location.replace(HOME[u.role]); throw new Error("角色不匹配"); }
    return u;
  }

  /* ---------- 渲染工具 ---------- */
  function icon(name, cls) {
    return '<svg class="' + (cls || "icon") + '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + (ICONS[name] || "") + "</svg>";
  }
  function tag(meta) { return '<span class="tag ' + meta.cls + '">' + meta.label + "</span>"; }
  function statusTag(status) { return tag(STATUS_META[status] || STATUS_META.draft); }
  function typeTag(t) { return tag(TYPE_META[t] || TYPE_META.normal); }
  function fbTag(t) { return t ? tag(FEEDBACK_META[t] || {}) : '<span class="cell-sub">未反馈</span>'; }
  function reviewTag(s) { return tag(REVIEW_META[s] || REVIEW_META.pending); }
  function docNo(id) { return "DOC-" + (200 + Number(String(id).slice(1))); }
  function qaNo(id) { return "QR-" + (100 + Number(String(id).slice(1))); }
  function userName(id) { const u = window.DB.users.find((x) => x.id === id); return u ? u.name : "未知"; }
  function esc(s) {
    return String(s == null ? "" : s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
  }

  /* ---------- Toast / 弹窗 ---------- */
  function showToast(msg, type) {
    type = type || "info";
    const wrap = document.getElementById("toastWrap");
    if (!wrap) return;
    const el = document.createElement("div");
    el.className = "toast " + type;
    el.innerHTML = icon(type === "success" ? "check-circle" : type === "error" ? "x-circle" : "info", "icon") + "<span>" + esc(msg) + "</span>";
    wrap.appendChild(el);
    setTimeout(() => { el.classList.add("out"); setTimeout(() => el.remove(), 300); }, 2800);
  }
  function openModal(id) { const m = document.getElementById(id); if (m) m.classList.add("open"); }
  function closeModal(id) { const m = document.getElementById(id); if (m) m.classList.remove("open"); }

  /* ---------- 壳初始化（shell 页统一调用） ---------- */
  function initShell() {
    const body = document.body;
    if (!body.dataset.page) return; // 登录页等无壳页面
    const u = requireAuth(body.dataset.role);
    const av = document.getElementById("navAvatar");
    const nm = document.getElementById("navUserName");
    const rn = document.getElementById("navRoleName");
    if (av) av.textContent = (u.name || "用").slice(0, 1);
    if (nm) nm.textContent = u.name;
    if (rn) rn.textContent = ROLE_NAME[u.role];
    const lo = document.getElementById("logoutBtn");
    if (lo) lo.addEventListener("click", logout);
    // 点遮罩关弹窗
    document.querySelectorAll(".modal-overlay").forEach((ov) => {
      ov.addEventListener("click", (e) => { if (e.target === ov) ov.classList.remove("open"); });
    });
    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape") document.querySelectorAll(".modal-overlay.open").forEach((ov) => ov.classList.remove("open"));
    });
  }
  document.addEventListener("DOMContentLoaded", initShell);

  return {
    HOME, ROLE_NAME, STATUS_META, TYPE_META, FEEDBACK_META, REVIEW_META, ICONS,
    getUser, saveUser, logout, requireAuth,
    icon, tag, statusTag, typeTag, fbTag, reviewTag, docNo, qaNo, userName, esc,
    showToast, openModal, closeModal
  };
})();
