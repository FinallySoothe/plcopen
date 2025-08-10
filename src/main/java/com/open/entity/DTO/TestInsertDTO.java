package com.open.entity.DTO;

import lombok.Data;

import java.util.List;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/6/24 15:21
 * @注释
 */
@Data
public class TestInsertDTO {
    private String testItem;
    private String description;
    private String example;
    private String itemChild;
    private String itemChildRule;
    private Integer projectId;
    private String category;
}
