package com.open.entity.VO;

import lombok.Data;

import java.util.List;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/6/18 16:26
 * @注释
 */
@Data
public class TestVO {
    private ProjectVO projectVOS;
    private List<TestColVO> testColVOS;
}
