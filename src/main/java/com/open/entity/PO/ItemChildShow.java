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
@TableName("item_child_show")
public class ItemChildShow {
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;
    private String itemChild;
    private Integer itemColId;
    private String itemChildSerial;
    private Integer flag;
    private int isCommon;
    private String description;
    private String example;
}
