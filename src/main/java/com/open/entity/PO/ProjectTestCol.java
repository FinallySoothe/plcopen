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
@TableName("project_test_col")
public class ProjectTestCol {
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;
    private Integer projectId;
    private Integer colId;
    private Integer isPassed;
    private String errorInfo;
}
