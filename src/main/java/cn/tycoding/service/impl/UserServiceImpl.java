package cn.tycoding.service.impl;

import cn.tycoding.entity.User;
import cn.tycoding.mapper.UserMapper;
import cn.tycoding.service.PasswordService;
import cn.tycoding.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordService passwordService;

    @Override
    public List<User> findAll() {
        return userMapper.findAll();
    }

    @Override
    public User findById(Long id) {
        return userMapper.findById(id);
    }

    @Override
    public void create(User user) {
        encodePasswordIfPresent(user);
        userMapper.create(user);
    }

    @Override
    public void delete(Long... ids) {
        for (Long id : ids) {
            userMapper.delete(id);
        }
    }

    @Override
    public void update(User user) {
        encodePasswordIfPresent(user);
        userMapper.update(user);
    }

    @Override
    public User findByName(String name) {
        return userMapper.findByName(name);
    }

    @Override
    public List<User> findByRole(Integer role) {
        return userMapper.findByRole(role);
    }

    @Override
    public void createUser(User user) {
        create(user);
    }

    @Override
    public void updateUser(User user) {
        update(user);
    }

    @Override
    public void deleteUser(Long id) {
        userMapper.delete(id);
    }

    @Override
    public boolean resetPassword(String username, String password) {
        return userMapper.updatePasswordByUsername(username, passwordService.encode(password)) > 0;
    }

    private void encodePasswordIfPresent(User user) {
        if (user != null && user.getPassword() != null && !user.getPassword().isEmpty()) {
            user.setPassword(passwordService.encode(user.getPassword()));
        }
    }
}
