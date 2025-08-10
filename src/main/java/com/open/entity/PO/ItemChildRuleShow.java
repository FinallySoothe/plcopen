package com.open.entity.PO;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "item_child_rule_show")
public class ItemChildRuleShow {
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;
    private String itemChildRule;
    private Integer itemChildShowId;
    private String itemChildRuleSerial;
    private Integer flag;
    private int isCommon;
    private String description;
    private String example;
}
