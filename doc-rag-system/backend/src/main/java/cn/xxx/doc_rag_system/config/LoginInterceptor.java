package cn.xxx.doc_rag_system.config;

import cn.xxx.doc_rag_system.common.ErrorCode;
import cn.xxx.doc_rag_system.common.LoginUser;
import cn.xxx.doc_rag_system.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录拦截器：/api/** 除注册/登录外全部校验登录态（BR-账号-01）。
 * 未登录 → HTTP 401 + A0001（前端跳转 UI-01 登录页）。
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    private final ObjectMapper objectMapper;

    public LoginInterceptor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        HttpSession session = request.getSession(false);
        LoginUser loginUser = session == null ? null
                : (LoginUser) session.getAttribute(LoginUser.SESSION_KEY);
        if (loginUser != null) {
            return true;
        }
        response.setStatus(ErrorCode.NOT_LOGGED_IN.getHttpStatus());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(ErrorCode.NOT_LOGGED_IN)));
        return false;
    }
}
