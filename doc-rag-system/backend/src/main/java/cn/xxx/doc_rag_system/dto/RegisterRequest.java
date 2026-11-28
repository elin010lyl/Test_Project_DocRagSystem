package cn.xxx.doc_rag_system.dto;

import jakarta.validation.constraints.NotBlank;

/** API-01 注册请求体（角色固定学生，FR-账号-01） */
public class RegisterRequest {

    @NotBlank(message = "用户名为必填项")
    private String username;

    @NotBlank(message = "密码为必填项")
    private String password;

    /** 显示昵称，可空（为空时默认取用户名） */
    private String name;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
