package com.open.entity.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class PassRateDTO {
    private String colName;
    private Integer colNum;
    private Integer passNum;
    private Integer failNum;
    private String passRate;
}
