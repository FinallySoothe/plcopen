package com.open.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.open.entity.DTO.ColDto;
import com.open.entity.PO.ItemChildShow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ItemChildShowMapper extends BaseMapper<ItemChildShow> {
    @Select("SELECT item_child_serial FROM item_child_show WHERE item_col_id = #{colId} ORDER BY id DESC LIMIT 1")
    String getLastItemChildSerial(@Param("colId") Integer colId);
    @Select("SELECT item_child_serial FROM item_child_show WHERE id = #{childId} ")
    String getItemChildSerialById(@Param("childId") Integer childId);

    @Select(" SELECT\n" +
            "  a.id id,\n" +
            "  #{testItem} testItem,\n" +
            "  a.item_child itemChild,\n" +
            "  a.item_child_serial serialNumber,\n" +
            "  b.error_info errorInfo,\n" +
            "  b.is_passed testResult\n" +
            " FROM\n" +
            "  item_child_show a\n" +
            " JOIN\n" +
            "  project_item_child_show b\n" +
            " ON\n" +
            "  a.id = b.item_child_show_id\n" +
            " WHERE a.item_col_id = #{id} and b.project_id = #{projectId} ")
    List<ColDto> selectListItemColDto(int id, String testItem, Integer projectId);
}
