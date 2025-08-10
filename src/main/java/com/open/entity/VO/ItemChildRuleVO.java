package com.open.entity.VO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/6/14 16:34
 * @注释
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ItemChildRuleVO {
    private Integer id;
    private String itemChildRule;
    private String number;
    private Integer flag;
    private String errorInfo;
    private Integer level;
}
