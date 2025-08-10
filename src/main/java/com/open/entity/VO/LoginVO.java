package com.open.entity.VO;

import com.open.entity.PO.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/6/12 10:56
 * @注释
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoginVO {
    private boolean success;
    private String message;
    private User user;
}
