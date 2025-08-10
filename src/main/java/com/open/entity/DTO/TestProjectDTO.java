package com.open.entity.DTO;

import com.open.entity.PO.TestProject;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class TestProjectDTO {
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
    private String[] categories;
    private List<String> complianceRules;
}
