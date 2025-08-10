package com.open.entity.PO;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@AllArgsConstructor
@NoArgsConstructor
@Data
@TableName("test_project")
public class TestProject {
    @TableId(value = "id", type = IdType.AUTO)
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
}
