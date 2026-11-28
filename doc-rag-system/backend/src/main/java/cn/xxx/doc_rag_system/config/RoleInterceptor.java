package cn.xxx.doc_rag_system.config;

import cn.xxx.doc_rag_system.common.ErrorCode;
import cn.xxx.doc_rag_system.common.LoginUser;
import cn.xxx.doc_rag_system.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.Arrays;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 角色拦截器：读取 @RequireRole 注解校验当前用户角色。
 * 角色不符 → HTTP 403 + A0002（前端 Toast 提示，不跳转）。
 * 必须在 LoginInterceptor 之后执行（登录态已保证）。
 */
@Component
public class RoleInterceptor implements HandlerInterceptor {

    private final ObjectMapper objectMapper;

    public RoleInterceptor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole == null) {
            return true;
        }
        HttpSession session = request.getSession(false);
        LoginUser loginUser = session == null ? null
                : (LoginUser) session.getAttribute(LoginUser.SESSION_KEY);
        if (loginUser != null && Arrays.asList(requireRole.value()).contains(loginUser.getRole())) {
            return true;
        }
        response.setStatus(ErrorCode.FORBIDDEN.getHttpStatus());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(ErrorCode.FORBIDDEN)));
        return false;
    }
}
