package com.open.entity.VO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/6/14 16:30
 * @注释
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ItemChildVO {
    private Integer id;
    private String itemChild;
    //private Integer itemColId;
    private String number;
    private Integer flag;
    private String errorInfo;
    private Integer level;
   // private boolean hasChildren;//是否有子项
   private List<ItemChildRuleVO> children;
}
