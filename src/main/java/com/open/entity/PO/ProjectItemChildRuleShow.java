package com.open.entity.PO;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

/**
 * 
 * @TableName project_item_child_rule_show
 */
@Data
@TableName(value ="project_item_child_rule_show")
public class ProjectItemChildRuleShow implements Serializable {
    /**
     * 
     */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /**
     * 项目id
     */
    private Integer projectId;

    /**
     * 测试项子项细分项id
     */
    private Integer itemChildRuleShowId;

    /**
     * 是否通过，0不通过，1通过
     */
    private Integer isPassed;
    private String errorInfo;
    @TableField(exist = false)
    private static final long serialVersionUID = 1L;


}