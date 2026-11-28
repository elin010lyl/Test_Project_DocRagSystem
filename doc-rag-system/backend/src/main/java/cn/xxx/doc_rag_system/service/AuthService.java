package cn.xxx.doc_rag_system.service;

import cn.xxx.doc_rag_system.common.BizException;
import cn.xxx.doc_rag_system.common.ErrorCode;
import cn.xxx.doc_rag_system.common.LoginUser;
import cn.xxx.doc_rag_system.dto.LoginRequest;
import cn.xxx.doc_rag_system.dto.RegisterRequest;
import cn.xxx.doc_rag_system.entity.User;
import cn.xxx.doc_rag_system.entity.UserVO;
import cn.xxx.doc_rag_system.mapper.UserMapper;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * MOD-01 账号认证：注册（角色固定学生）、登录、登出。
 * 业务规则：用户名唯一（A0301）、登录失败统一提示（A0302，不区分项）。
 */
@Service
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public UserVO register(RegisterRequest req) {
        String username = req.getUsername() == null ? "" : req.getUsername().trim();
        if (username.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "用户名为必填项");
        }
        if (req.getPassword() == null || req.getPassword().length() < 6) {
            throw new BizException(ErrorCode.PARAM_INVALID, "密码长度至少 6 位");
        }
        if (userMapper.countByUsername(username) > 0) {
            throw new BizException(ErrorCode.USERNAME_EXISTS);
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setName(req.getName() != null && !req.getName().trim().isEmpty()
                ? req.getName().trim() : username);
        user.setRole("student"); // 注册角色固定学生
        userMapper.insert(user);
        return user.toVO();
    }

    public UserVO login(LoginRequest req, HttpSession session) {
        User user = userMapper.findByUsername(req.getUsername() == null ? "" : req.getUsername().trim());
        // 统一提示：不区分“用户名不存在”与“密码错误”
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new BizException(ErrorCode.LOGIN_FAILED);
        }
        session.setAttribute(LoginUser.SESSION_KEY, LoginUser.from(user));
        return user.toVO();
    }

    public void logout(HttpSession session) {
        session.invalidate();
    }

    public UserVO me(LoginUser loginUser) {
        return new UserVO(loginUser.getId(), loginUser.getUsername(), loginUser.getName(), loginUser.getRole());
    }
}
