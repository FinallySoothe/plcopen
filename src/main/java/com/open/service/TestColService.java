package com.open.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.open.entity.DTO.ColDto;
import com.open.entity.DTO.IsPassDTO;
import com.open.entity.DTO.TestInsertDTO;
import com.open.entity.DTO.TestUpdataDTO;
import com.open.entity.PO.TestCol;
import com.open.entity.VO.ResultVO;
import com.open.entity.VO.TestVO;
import com.open.entity.VO.TestDetailVO;

import java.util.List;
import java.util.concurrent.ExecutionException;


public interface TestColService extends IService<TestCol> {
    public Page<TestVO> getTestCols(int page, int size, String category, Integer projectId);
    public TestDetailVO getDetails(Integer colId, Integer childId, Integer ruleId, Integer projectId);
    public ResultVO updateTest(TestUpdataDTO testUpdataDTO);
    public List<String> getTestColList(String category,Integer projectId);
    public List<String> getTestColChildList(String testItem,Integer projectId);
    public List<String> getTestColChildRuleList(String itemChild,Integer projectId);
    public ResultVO insertTest(TestInsertDTO testInsertDTO);
    public boolean deleteTest(Integer colId, Integer childId, Integer ruleId, Integer projectId);
    public boolean setIsPass(IsPassDTO isPassDTO);

    List<ColDto> getTestShowTable(Integer projectId) throws ExecutionException, InterruptedException;

    List<ColDto> getTestShowTableWithCategory(Integer id, String testColName);

    TestVO getTestVO(Integer projectId);
}
