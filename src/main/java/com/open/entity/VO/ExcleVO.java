package com.open.entity.VO;

import com.open.entity.DTO.ColDto;
import com.open.entity.DTO.PassRateDTO;
import com.open.entity.PO.TestProject;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class ExcleVO {
    private TestProject testProject;
    private Integer testPassNum;
    private Integer testNotPassNum;
    private String testPassRate;
    private String testNotPassRate;
    private String testRate;
    private String activateCategory;
    private List<ColDto> colDtos;
    private Map<String, PassRateDTO> testColPassRateMap;
    private List<PassRateDTO> passRateDTOS;

}
