package cn.xxx.doc_rag_system.entity;

/**
 * 用户视图对象：不含密码哈希，作为登录/注册/当前用户的接口出参。
 */
public class UserVO {

    private Long id;
    private String username;
    private String name;
    private String role;

    public UserVO() {
    }

    public UserVO(Long id, String username, String name, String role) {
        this.id = id;
        this.username = username;
        this.name = name;
        this.role = role;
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
