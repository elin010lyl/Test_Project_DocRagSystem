package cn.xxx.doc_rag_system.controller;

import cn.xxx.doc_rag_system.common.LoginUser;
import cn.xxx.doc_rag_system.common.Result;
import cn.xxx.doc_rag_system.dto.LoginRequest;
import cn.xxx.doc_rag_system.dto.RegisterRequest;
import cn.xxx.doc_rag_system.entity.UserVO;
import cn.xxx.doc_rag_system.service.AuthService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：API-01 注册、API-02 登录、API-03 登出、当前用户。
 * 除注册/登录外均需登录（LoginInterceptor，BR-账号-01）。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** API-01 POST /api/auth/register 学生自助注册（角色固定学生） */
    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterRequest req) {
        return Result.ok(authService.register(req));
    }

    /** API-02 POST /api/auth/login 登录（失败统一提示 A0302） */
    @PostMapping("/login")
    public Result<UserVO> login(@Valid @RequestBody LoginRequest req, HttpSession session) {
        return Result.ok(authService.login(req, session));
    }

    /** API-03 POST /api/auth/logout 登出 */
    @PostMapping("/logout")
    public Result<Void> logout(HttpSession session) {
        authService.logout(session);
        return Result.ok(null);
    }

    /** GET /api/auth/me 当前登录用户（前端刷新后恢复会话用） */
    @GetMapping("/me")
    public Result<UserVO> me(HttpSession session) {
        LoginUser loginUser = (LoginUser) session.getAttribute(LoginUser.SESSION_KEY);
        return Result.ok(authService.me(loginUser));
    }
}
