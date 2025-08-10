package com.open.entity.VO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class TestProjectVO {
    private Integer id;
    private String testName;
    private String serialNumber;
    private String company;
    private String createTime;
    private String type;
    private String laboratory;
    private Integer flag;
    private String phone;
    private String email;
    private String activateCategory;
    private List<String> activeCategories;
    private List<String> blSonCategories;
}
