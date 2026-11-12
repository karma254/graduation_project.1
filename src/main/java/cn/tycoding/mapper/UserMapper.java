package cn.tycoding.mapper;

import cn.tycoding.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @auther TyCoding
 * @date 2018/9/28
 */
@Mapper
public interface UserMapper {

    List<User> findAll();

    User findById(Long id);

    void create(User user);

    void delete(Long id);

    void update(User user);

    User findByName(String name);

    int updatePasswordByUsername(@Param("username") String username, @Param("password") String password);

    List<User> findByRole(Integer role);

    List<User> findByStatus(Integer status);
}
