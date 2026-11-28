package cn.xxx.doc_rag_system.controller;

import cn.xxx.doc_rag_system.common.LoginUser;
import cn.xxx.doc_rag_system.common.Result;
import cn.xxx.doc_rag_system.config.RequireRole;
import cn.xxx.doc_rag_system.dto.DocumentVO;
import cn.xxx.doc_rag_system.dto.ReviewRequest;
import cn.xxx.doc_rag_system.service.ReviewService;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 审核接口（管理员）：API-08 待审核列表、API-09 审核通过/驳回。
 * 自审拒绝与并发校验在 ReviewService（BR-文档-03/04/06）。
 */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /** API-08 GET /api/reviews/pending 待审核列表 */
    @RequireRole("admin")
    @GetMapping("/pending")
    public Result<List<DocumentVO>> pending() {
        return Result.ok(reviewService.pending());
    }

    /** API-09 POST /api/reviews/{id} 审核：{approve:true} 或 {approve:false, reason:"必填"} */
    @RequireRole("admin")
    @PostMapping("/{id}")
    public Result<DocumentVO> review(@PathVariable Long id,
                                     @RequestBody ReviewRequest req,
                                     HttpSession session) {
        LoginUser loginUser = (LoginUser) session.getAttribute(LoginUser.SESSION_KEY);
        return Result.ok(reviewService.review(loginUser, id, req));
    }
}
