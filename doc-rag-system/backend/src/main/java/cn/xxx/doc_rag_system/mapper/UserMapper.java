package cn.xxx.doc_rag_system.mapper;

import cn.xxx.doc_rag_system.entity.User;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

/**
 * user 账号表 Mapper（M1 仅需按用户名查询、判重与插入）。
 */
@Mapper
public interface UserMapper {

    @Select("SELECT id, username, password, name, role, created_at FROM `user` WHERE username = #{username}")
    User findByUsername(String username);

    @Select("SELECT COUNT(*) FROM `user` WHERE username = #{username}")
    int countByUsername(String username);

    @Insert("INSERT INTO `user`(username, password, name, role) VALUES(#{username}, #{password}, #{name}, #{role})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(User user);
}
