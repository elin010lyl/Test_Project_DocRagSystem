package cn.xxx.doc_rag_system.controller;

import cn.xxx.doc_rag_system.common.LoginUser;
import cn.xxx.doc_rag_system.common.Result;
import cn.xxx.doc_rag_system.config.RequireRole;
import cn.xxx.doc_rag_system.dto.FeedbackRequest;
import cn.xxx.doc_rag_system.dto.FeedbackReviewRequest;
import cn.xxx.doc_rag_system.dto.FeedbackVO;
import cn.xxx.doc_rag_system.service.FeedbackService;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 反馈接口：API-18 提交（学生/本人记录）、API-19 列表（教师只读/管理员）、API-20 复核（仅管理员）。
 * 教师调用 API-20 被拦截器拒绝（A0002，AC-反馈-02）。
 */
@RestController
@RequestMapping("/api/feedbacks")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    /** API-18 POST /api/feedbacks {qaRecordId, type, comment} */
    @RequireRole("student")
    @PostMapping
    public Result<FeedbackVO> submit(@RequestBody(required = false) FeedbackRequest req,
                                     HttpSession session) {
        LoginUser loginUser = (LoginUser) session.getAttribute(LoginUser.SESSION_KEY);
        return Result.ok(feedbackService.submit(loginUser, req));
    }

    /** API-19 GET /api/feedbacks/all（教师只读/管理员） */
    @RequireRole({"teacher", "admin"})
    @GetMapping("/all")
    public Result<List<FeedbackVO>> all() {
        return Result.ok(feedbackService.list());
    }

    /** API-20 POST /api/feedbacks/{id}/review {result: confirmed|ignored}（仅管理员） */
    @RequireRole("admin")
    @PostMapping("/{id}/review")
    public Result<FeedbackVO> review(@PathVariable Long id,
                                     @RequestBody(required = false) FeedbackReviewRequest req,
                                     HttpSession session) {
        LoginUser loginUser = (LoginUser) session.getAttribute(LoginUser.SESSION_KEY);
        return Result.ok(feedbackService.review(loginUser, id, req));
    }
}
