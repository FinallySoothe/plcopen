package com.open.entity.VO;

import lombok.Data;

import java.util.List;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/6/18 17:30
 * @注释
 */
@Data
public class TestDetailVO {
    private Integer id;
    private String testItem;
    private String description;
    private String example;
    private List<String> itemChild;
    private List<String> itemChildRule;
}
