package com.open.entity.DTO;

import com.open.entity.PO.TestProject;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExcelDTO {
    private TestProject testProject;
    private List<ColDto> colDtos;
}
