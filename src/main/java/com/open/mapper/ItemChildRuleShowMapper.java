package com.open.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.open.entity.DTO.ColDto;
import com.open.entity.PO.ItemChildRuleShow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ItemChildRuleShowMapper extends BaseMapper<ItemChildRuleShow> {
    @Select("SELECT item_child_rule_serial FROM item_child_rule_show WHERE item_child_show_id = #{childShowId} ORDER BY id DESC LIMIT 1")
    String getLastItemChildRuleSerial(@Param("childShowId") Integer childShowId);


    @Select(" SELECT\n" +
            " a.id id,\n" +
            " #{testItem} testItem,\n" +
            " #{itemChild} itemChild,\n" +
            "  a.item_child_rule itemChildRule,\n" +
            "  a.item_child_rule_serial serialNumber,\n" +
            "  b.error_info errorInfo,\n" +
            "  b.is_passed testResult\n" +
            "FROM\n" +
            "item_child_rule_show a\n" +
            "JOIN\n" +
            "project_item_child_rule_show b\n" +
            "ON\n" +
            "a.id = b.item_child_rule_show_id\n" +
            "where a.item_child_show_id = #{id} and project_id = #{projectId}")
    List<ColDto> selectRuleDto(@Param("testItem") String testItem,
                               @Param("itemChild") String itemChild,
                               @Param("id") Integer id,
                               @Param("projectId") Integer projectId);
}
