package com.open.entity.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ColDto {
    private int id;
    private String serialNumber;
    private String testItem;
    private String itemChild;
    private String itemChildRule;
    private String testResult;
    private String errorInfo;


}
