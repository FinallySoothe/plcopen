package com.open.controller;

import com.open.common.R;
import com.open.entity.PO.User;
import com.open.entity.VO.LoginVO;
import com.open.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/6/12 10:56
 * @注释
 */
@RestController
@RequestMapping("/user")
public class UserController {
    @Autowired
    private UserService userService;
    @PostMapping("login")
    public Mono<R<LoginVO>> login(@RequestBody User user) {
        try {
            LoginVO loginVO = userService.UserLogin(user);
            if (loginVO.isSuccess()) {
                return Mono.just(R.ok(loginVO));
            }
            else {
                return Mono.just(R.fail(loginVO));
            }
        } catch (Exception e) {
            return Mono.just(R.fail(e.getMessage()));
        }
    }

}
