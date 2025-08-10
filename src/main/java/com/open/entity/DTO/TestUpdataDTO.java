package com.open.entity.DTO;

import lombok.Data;

import java.util.List;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/6/18 17:30
 * @注释
 */
@Data
public class TestUpdataDTO {
    private Integer colId;
    private Integer childId;
    private Integer ruleId;
    private String description;
    private String example;
}
