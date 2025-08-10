package com.open.entity.DTO;

import lombok.Data;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/7/26 16:38
 * @注释
 */
@Data
public class IsPassDTO {
    private Integer colId;
    private Integer childId;
    private Integer ruleId;
    private Integer flag;
    private Integer projectId;
    private String errorInfo;
}
