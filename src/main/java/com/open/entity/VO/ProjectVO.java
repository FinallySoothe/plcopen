package com.open.entity.VO;

import lombok.Data;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/6/18 16:16
 * @注释
 */
@Data
public class ProjectVO {
    private Integer id;
    private String testName;
    private String serial_number;
    private String company;
    private String createTime;
    private String type;
    private String laboratory;
    private Integer flag;
    private String phone;
    private String email;
}
