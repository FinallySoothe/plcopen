package com.open.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.open.entity.DTO.ColDto;
import com.open.entity.DTO.PassRateDTO;
import com.open.entity.PO.TestProject;
import org.apache.poi.openxml4j.exceptions.InvalidFormatException;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;

public interface TestProjectService extends IService<TestProject> {
    void downLoadExcel(HttpServletResponse response, TestProject testProject, List<ColDto> testShowTable, int testPassNum, int testNotPassNum, double testRate, double testNotPassRate, double testPassRate, String activateCategory, Map<String, PassRateDTO> testColRateMap) throws IOException, InvalidFormatException;
    void downLoadExcel1(HttpServletResponse response, TestProject testProject, List<ColDto> testShowTable, int testPassNum, int testNotPassNum, double testRate, double testNotPassRate, double testPassRate, String activateCategory, Map<String, PassRateDTO> testColRateMap) throws IOException, InvalidFormatException;


}


