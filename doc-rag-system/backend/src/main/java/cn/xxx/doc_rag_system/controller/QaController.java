package cn.xxx.doc_rag_system.controller;

import cn.xxx.doc_rag_system.common.LoginUser;
import cn.xxx.doc_rag_system.common.Result;
import cn.xxx.doc_rag_system.config.RequireRole;
import cn.xxx.doc_rag_system.dto.AskRequest;
import cn.xxx.doc_rag_system.dto.AskResult;
import cn.xxx.doc_rag_system.service.QaService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 提问接口（API-15，Q-05 已确认仅学生提问）。
 * M3 阶段为降级路径：知识库索引未构建（M4 接入检索与生成），按"检索为空"返回 no_evidence 并保存记录。
 */
@RestController
@RequestMapping("/api/qa")
public class QaController {

    private final QaService qaService;

    public QaController(QaService qaService) {
        this.qaService = qaService;
    }

    /** API-15 POST /api/qa/ask {question} */
    @RequireRole("student")
    @PostMapping("/ask")
    public Result<AskResult> ask(HttpSession session, @RequestBody(required = false) AskRequest req) {
        LoginUser loginUser = (LoginUser) session.getAttribute(LoginUser.SESSION_KEY);
        return Result.ok(qaService.ask(loginUser, req));
    }
}
