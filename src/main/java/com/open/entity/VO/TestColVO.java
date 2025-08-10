package com.open.entity.VO;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/6/12 16:09
 * @注释
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TestColVO {
    private Integer id;
    private String number;
    private String testItem;
    private String description;
    private String example;
    private String errorInfo;
    private String category;
    private Integer flag;
    private Integer level;
    private List<ItemChildVO> children;
}
