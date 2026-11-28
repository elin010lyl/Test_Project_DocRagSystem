package cn.xxx.doc_rag_system.common;

import cn.xxx.doc_rag_system.entity.User;

/**
 * 登录态会话对象：登录成功后写入 HttpSession，由 LoginInterceptor 读取。
 * 服务端以此判定身份与角色，不信任前端参数（7.1 认证与权限原则）。
 */
public class LoginUser {

    /** HttpSession 中的属性 key */
    public static final String SESSION_KEY = "loginUser";

    private Long id;
    private String username;
    private String name;
    private String role;

    public LoginUser() {
    }

    public LoginUser(Long id, String username, String name, String role) {
        this.id = id;
        this.username = username;
        this.name = name;
        this.role = role;
    }

    public static LoginUser from(User user) {
        return new LoginUser(user.getId(), user.getUsername(), user.getName(), user.getRole());
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
