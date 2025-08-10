package com.open.entity.ThreadBean;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.open.entity.DTO.ColDto;
import com.open.entity.PO.ItemChildRuleShow;
import com.open.entity.PO.ItemChildShow;
import com.open.entity.PO.ProjectTestCol;
import com.open.entity.PO.TestCol;
import com.open.mapper.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.checkerframework.checker.units.qual.C;

import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ReadColDtoThread implements Callable<List<ColDto>> {
    private Integer projectId;
    private String category;
    private ProjectTestColMapper projectTestColMapper;
    private TestColMapper testColMapper;
    private ItemChildShowMapper itemChildShowMapper;
    private ProjectItemChildShowMapper projectItemChildShowMapper;
    private ItemChildRuleShowMapper itemChildRuleShowMapper;
    private ProjectItemChildRuleShowMapper projectItemChildRuleShowMapper;
    private List<List<ColDto>> totalColDtoList;
    private CountDownLatch countDownLatch;
    @Override
    public List<ColDto> call() throws Exception {
        try {
            List<ColDto> colDtos = new ArrayList<>();
            List<ColDto> testColDto = testColMapper.selectColDto(projectId,category);
            for (ColDto colDto : testColDto) {
                colDtos.add(colDto);
                List<ColDto> itemColDto = itemChildShowMapper.selectListItemColDto(colDto.getId(),colDto.getTestItem(),projectId);
                for (ColDto itemDto : itemColDto) {
                    colDtos.add(itemDto);
                    List<ColDto> ruleDtos = itemChildRuleShowMapper.selectRuleDto(colDto.getTestItem(),itemDto.getItemChild(), itemDto.getId(),projectId);
                    for (ColDto ruleDto : ruleDtos) {
                        ruleDto.setTestItem(colDto.getTestItem());
                        ruleDto.setItemChild(colDto.getItemChild());
                        colDtos.add(ruleDto);
                    }
                }
            }
            synchronized (totalColDtoList){
                totalColDtoList.add(colDtos);
            }
            return colDtos;
        }finally {
            countDownLatch.countDown();
        }

    }
}
