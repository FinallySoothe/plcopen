package com.open.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.open.entity.DTO.ColDto;
import com.open.entity.PO.TestCol;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface TestColMapper extends BaseMapper<TestCol> {
    @Select("SELECT serial_number FROM test_col WHERE category=#{category} ORDER BY id DESC LIMIT 1")
    String getLastSerialNumber(@Param("category") String category);

    @Select("SELECT\n"+
            "a.id id,"+
            "  a.serial_number serialNumber,\n" +
            "  a.test_item testItem,\n" +
            "  b.error_info errorInfo,\n" +
            "  b.is_passed testResult\n" +
            "FROM\n" +
            "  test_col a\n" +
            "JOIN\n" +
            "  project_test_col b\n" +
            "ON\n" +
            "  a.id = b.col_id\n" +
            "where project_id = #{projectId} and category = #{category}")
    List<ColDto> selectColDto(Integer projectId, String category);
}
