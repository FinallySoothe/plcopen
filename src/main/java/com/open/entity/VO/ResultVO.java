package com.open.entity.VO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/7/2 10:20
 * @注释
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResultVO {
    private boolean success;
    private String message;

}
