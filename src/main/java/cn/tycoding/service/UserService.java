package cn.tycoding.service;

import cn.tycoding.entity.User;

import java.util.List;

/**
 * @auther TyCoding
 * @date 2018/9/28
 */
public interface UserService extends BaseService<User> {

    User findByName(String name);

    List<User> findByRole(Integer role);

    void createUser(User user);

    void updateUser(User user);

    void deleteUser(Long id);

    boolean resetPassword(String username, String password);
}
