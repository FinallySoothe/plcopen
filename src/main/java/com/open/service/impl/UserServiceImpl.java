package com.open.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.open.entity.PO.User;
import com.open.entity.VO.LoginVO;
import com.open.mapper.UserMapper;
import com.open.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
    @Autowired
    private UserMapper userMapper;
    @Override
    public LoginVO UserLogin(User user) {
        if (user.getUsername().isEmpty()) {
            return new LoginVO(false, "用户名为空！", null);
        }

        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, user.getUsername());
        User selectUser = userMapper.selectOne(queryWrapper);

        if (selectUser == null) {
            return new LoginVO(false, "用户不存在！", null);
        }

        String password = selectUser.getPassword();
        if (!password.equals(user.getPassword())) {
            return new LoginVO(false, "密码错误！", null);
        }

        return new LoginVO(true, "登录成功！", selectUser);
    }
}
