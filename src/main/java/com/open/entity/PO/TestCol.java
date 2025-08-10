package com.open.entity.PO;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@TableName("test_col")
public class TestCol {
    @TableId(value = "id", type = IdType.AUTO)
     private Integer id;
     private String serialNumber;
     private String testItem;
     private String description;
     private String example;
     private String category;
     private Integer flag;
     private int isCommon;

}
