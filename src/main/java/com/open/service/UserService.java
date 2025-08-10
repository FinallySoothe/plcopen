package com.open.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.open.entity.PO.User;
import com.open.entity.VO.LoginVO;

public interface UserService extends IService<User> {
    public LoginVO UserLogin(User user);
}
