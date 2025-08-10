package com.open.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.open.entity.DTO.ColDto;
import com.open.entity.DTO.PassRateDTO;
import com.open.entity.PO.*;
import com.open.entity.VO.*;
import com.open.mapper.*;
import com.open.service.TestColService;
import com.open.service.TestProjectService;
import org.apache.poi.hssf.util.HSSFColor;
import org.apache.poi.openxml4j.exceptions.InvalidFormatException;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.ResourceUtils;

import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TestProjectServiceImpl extends ServiceImpl<TestProjectMapper, TestProject> implements TestProjectService {
    @Autowired
    private TestColMapper testColMapper;
    @Autowired
    private TestProjectMapper testProjectMapper;
    @Autowired
    private TestCategoryMapper testCategoryMapper;
    @Autowired
    private ItemChildShowMapper itemChildShowMapper;

    @Autowired
    private ItemChildRuleShowMapper itemChildRuleShowMapper;

    @Autowired
    private ProjectTestColMapper projectTestColMapper;

    @Autowired
    private ProjectItemChildShowMapper projectItemChildShowMapper;

    @Autowired
    private ProjectItemChildRuleShowMapper projectItemChildRuleShowMapper;
    @Value("${filePath}")
    private String filePath;

    @Override
    public void downLoadExcel(HttpServletResponse response, TestProject testProject, List<ColDto> testShowTable, int testPassNum, int testNotPassNum, double testRate, double testNotPassRate, double testPassRate, String activateCategory, Map<String, PassRateDTO> testColRateMap) throws IOException, InvalidFormatException {
        File file = new File(ResourceUtils.getURL("classpath:").getPath());
        File modelFile = new File(filePath, "/modelMode.xlsx");
        Workbook workbook = new XSSFWorkbook(modelFile);
        // 创建字体样式
        Font font = workbook.createFont();
        font.setColor(IndexedColors.GREEN.getIndex()); // 设置字体颜色为绿色
        font.setBold(true); // 设置字体加粗
        font.setFontHeightInPoints((short) 11); // 设置字体大小为11号
        Font bigFont = workbook.createFont();
        bigFont.setColor(IndexedColors.GREEN.getIndex()); // 设置字体颜色为绿色
        bigFont.setBold(true); // 设置字体加粗
        bigFont.setFontHeightInPoints((short) 22); // 设置字体大小为11号
        // 创建单元格样式
        CellStyle cellStyle = workbook.createCellStyle();
        cellStyle.setFont(font); // 应用字体样式
        cellStyle.setAlignment(HorizontalAlignment.CENTER);
        // 创建单元格样式
        CellStyle cellStyleBig = workbook.createCellStyle();
        cellStyleBig.setFont(bigFont); // 应用字体样式
        cellStyleBig.setAlignment(HorizontalAlignment.CENTER);
        // 创建单元格样式
        CellStyle cellStyleAboutCol = workbook.createCellStyle();
        Font fontAboutCol = workbook.createFont();
        fontAboutCol.setFontName("微软雅黑");
        fontAboutCol.setColor(IndexedColors.WHITE.getIndex());
        fontAboutCol.setFontHeightInPoints((short) 12);
        fontAboutCol.setBold(true);
        byte[] rgb = new byte[]{(byte) 0x33, (byte) 0x99, (byte) 0x66};  // 对应 RGB: (255, 87, 51)
        XSSFColor customColor = new XSSFColor(rgb, null);  // null 表示使用默认的颜色调色板
        ((XSSFCellStyle) cellStyleAboutCol).setFillForegroundColor(customColor);
        cellStyleAboutCol.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        cellStyleAboutCol.setFont(fontAboutCol);
        cellStyleAboutCol.setAlignment(HorizontalAlignment.CENTER);
        cellStyleAboutCol.setVerticalAlignment(VerticalAlignment.CENTER);
        // 设置上边框
        cellStyleAboutCol.setBorderTop(BorderStyle.THIN);
        // 设置下边框
        cellStyleAboutCol.setBorderBottom(BorderStyle.THIN);
        // 设置左边框
        cellStyleAboutCol.setBorderLeft(BorderStyle.THIN);
        // 设置右边框
        cellStyleAboutCol.setBorderRight(BorderStyle.THIN);
        //获取测试项目信息
        Sheet sheet = workbook.getSheetAt(0);
        Row row = null;
        Cell cell = null;
        row = sheet.createRow(1);
        cell = row.createCell(0);
        cell.setCellValue("测试机构");
        cell.setCellStyle(cellStyle);
        cell = row.createCell(1);
        cell.setCellValue(testProject.getCompany());
        cell.setCellStyle(cellStyle);
        row = sheet.createRow(2);
        cell = row.createCell(0);
        cell.setCellValue("测试单号");
        cell.setCellStyle(cellStyle);
        cell = row.createCell(1);
        cell.setCellValue(testProject.getSerialNumber());
        cell.setCellStyle(cellStyle);
        row = sheet.createRow(3);
        cell = row.createCell(0);
        cell.setCellValue("测试项目");
        cell.setCellStyle(cellStyle);
        cell = row.createCell(1);
        cell.setCellValue(activateCategory);
        cell.setCellStyle(cellStyle);
        row = sheet.createRow(4);
        cell = row.createCell(0);
        cell.setCellValue("联系电话");
        cell.setCellStyle(cellStyle);
        cell = row.createCell(1);
        cell.setCellValue(testProject.getPhone());
        cell.setCellStyle(cellStyle);
        row = sheet.createRow(5);
        cell = row.createCell(0);
        cell.setCellValue("联系邮箱");
        cell.setCellStyle(cellStyle);
        cell = row.createCell(1);
        cell.setCellValue(testProject.getEmail());
        cell.setCellStyle(cellStyle);
        row = sheet.createRow(6);
        cell = row.createCell(0);
        cell.setCellValue("测试时间");
        cell.setCellStyle(cellStyle);
        cell = row.createCell(1);
        cell.setCellValue(testProject.getCreateTime());
        cell.setCellStyle(cellStyle);
        row = sheet.createRow(10);
        cell = row.createCell(0);
        cell.setCellValue("1");
        cell.setCellStyle(cellStyle);
        cell = row.createCell(1);
        cell.setCellValue("测试通过");
        cell.setCellStyle(cellStyle);
        cell = row.createCell(2);
        cell.setCellValue(testPassNum);
        cell.setCellStyle(cellStyle);
        cell = row.createCell(3);
        cell.setCellValue(String.format("%.1f", testPassRate) + "%");
        cell.setCellStyle(cellStyle);
        cell = row.createCell(4);
        cell.setCellValue(String.format("%.1f", testRate) + "%");
        cell.setCellStyle(cellStyleBig);
        row = sheet.createRow(11);
        cell = row.createCell(0);
        cell.setCellValue("2");
        cell.setCellStyle(cellStyle);
        cell = row.createCell(1);
        cell.setCellValue("测试不通过");
        cell.setCellStyle(cellStyle);
        cell = row.createCell(2);
        cell.setCellValue(testNotPassNum);
        cell.setCellStyle(cellStyle);
        cell = row.createCell(3);
        cell.setCellValue(String.format("%.1f", testNotPassRate) + "%");
        cell.setCellStyle(cellStyle);
        int indexRowByInsert = 14;
        for (Map.Entry<String, PassRateDTO> entry : testColRateMap.entrySet()) {
            indexRowByInsert++;
            row = sheet.createRow(indexRowByInsert);
            cell = row.createCell(0);
            cell.setCellValue(entry.getKey());
            cell.setCellStyle(cellStyle);
            cell = row.createCell(1);
            cell.setCellValue(entry.getValue().getColNum());
            cell.setCellStyle(cellStyle);
            cell = row.createCell(2);
            cell.setCellValue(entry.getValue().getPassNum());
            cell.setCellStyle(cellStyle);
            cell = row.createCell(3);
            cell.setCellValue(entry.getValue().getFailNum());
            cell.setCellStyle(cellStyle);
            if (indexRowByInsert != 14) {
                CellRangeAddress cellRangeAddress = new CellRangeAddress(indexRowByInsert, indexRowByInsert, 4, 5);
                sheet.addMergedRegion(cellRangeAddress);
            }
            cell = row.createCell(4);
            cell.setCellValue(entry.getValue().getPassRate());
            cell.setCellStyle(cellStyle);
        }
        row = sheet.createRow(indexRowByInsert + 1);
        CellRangeAddress cellRangeAddress = new CellRangeAddress(indexRowByInsert + 1, indexRowByInsert + 2, 0, 5);
        sheet.addMergedRegion(cellRangeAddress);
        row = sheet.createRow(indexRowByInsert + 1);
        cell = row.createCell(0);
        cell.setCellValue("测试项目明细");
        cell.setCellStyle(cellStyleAboutCol);
        cell = row.createCell(1);
        cell.setCellStyle(cellStyleAboutCol);
        cell = row.createCell(2);
        cell.setCellStyle(cellStyleAboutCol);
        cell = row.createCell(3);
        cell.setCellStyle(cellStyleAboutCol);
        cell = row.createCell(4);
        cell.setCellStyle(cellStyleAboutCol);
        cell = row.createCell(5);
        cell.setCellStyle(cellStyleAboutCol);
        row = sheet.createRow(indexRowByInsert + 2);
        cell = row.createCell(0);
        cell.setCellStyle(cellStyleAboutCol);
        cell = row.createCell(5);
        cell.setCellStyle(cellStyleAboutCol);
        row = sheet.createRow(indexRowByInsert + 3);
        cell = row.createCell(0);
        cell.setCellValue("序号");
        cell.setCellStyle(cellStyleAboutCol);
        cell = row.createCell(1);
        cell.setCellValue("测试项");
        cell.setCellStyle(cellStyleAboutCol);
        cell = row.createCell(2);
        cell.setCellValue("测试子项");
        cell.setCellStyle(cellStyleAboutCol);
        cell = row.createCell(3);
        cell.setCellValue("测试子项细分项");
        cell.setCellStyle(cellStyleAboutCol);
        cell = row.createCell(4);
        cell.setCellValue("测试结果");
        cell.setCellStyle(cellStyleAboutCol);
        cell = row.createCell(5);
        cell.setCellValue("备注");
        cell.setCellStyle(cellStyleAboutCol);
        int rowIndex = indexRowByInsert + 4;
        for (ColDto colDto : testShowTable) {
            row = sheet.createRow(rowIndex);
            cell = row.createCell(0);
            cell.setCellValue(colDto.getSerialNumber());
            cell = row.createCell(1);
            cell.setCellValue(colDto.getTestItem());
            cell = row.createCell(2);
            cell.setCellValue(colDto.getItemChild());
            cell = row.createCell(3);
            cell.setCellValue(colDto.getItemChildRule());
            cell = row.createCell(4);
            cell.setCellValue(colDto.getTestResult());
            cell = row.createCell(5);
            cell.setCellValue(colDto.getErrorInfo());
            rowIndex++;
        }
        String filename = "PLC测试报告.xlsx";
        response.setHeader("content-disposition", "attachment;filename=" + new String(filename.getBytes(), "ISO8859-1"));
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        workbook.write(response.getOutputStream());
    }

    @Override
    public void downLoadExcel1(HttpServletResponse response, TestProject testProject, List<ColDto> testShowTable, int testPassNum, int testNotPassNum, double testRate, double testNotPassRate, double testPassRate, String activateCategory, Map<String, PassRateDTO> testColRateMap) throws IOException, InvalidFormatException {
        File modelFile = new File(filePath, "/modelMode.xlsx");
        Workbook workbook = new XSSFWorkbook(modelFile);
        //创建项目表格样式
        CellStyle projectCellStyle = getProjectCellStyle(workbook);
        //创建测试通过率大字的样式
        CellStyle passRateCellStyle = getPassRateCellStyle(workbook);
        //创建测试结果表头样式
        CellStyle testColInfoHead = getTestColInfoHead(workbook);
        //获取测试项目信息
        Sheet sheet = workbook.getSheetAt(0);



    }

    private CellStyle getTestColInfoHead(Workbook workbook) {
        CellStyle cellStyleAboutCol = workbook.createCellStyle();
        Font fontAboutCol = workbook.createFont();
        fontAboutCol.setFontName("微软雅黑");
        fontAboutCol.setColor(IndexedColors.WHITE.getIndex());
        fontAboutCol.setFontHeightInPoints((short) 12);
        fontAboutCol.setBold(true);
        byte[] rgb = new byte[]{(byte) 0x33, (byte) 0x99, (byte) 0x66};  // 对应 RGB: (255, 87, 51)
        XSSFColor customColor = new XSSFColor(rgb, null);  // null 表示使用默认的颜色调色板
        ((XSSFCellStyle) cellStyleAboutCol).setFillForegroundColor(customColor);
        cellStyleAboutCol.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        cellStyleAboutCol.setFont(fontAboutCol);
        cellStyleAboutCol.setAlignment(HorizontalAlignment.CENTER);
        cellStyleAboutCol.setVerticalAlignment(VerticalAlignment.CENTER);
        // 设置上边框
        cellStyleAboutCol.setBorderTop(BorderStyle.THIN);
        // 设置下边框
        cellStyleAboutCol.setBorderBottom(BorderStyle.THIN);
        // 设置左边框
        cellStyleAboutCol.setBorderLeft(BorderStyle.THIN);
        // 设置右边框
        cellStyleAboutCol.setBorderRight(BorderStyle.THIN);
        return cellStyleAboutCol;
    }

    private CellStyle getPassRateCellStyle(Workbook workbook) {
        Font bigFont = workbook.createFont();
        bigFont.setColor(IndexedColors.GREEN.getIndex()); // 设置字体颜色为绿色
        bigFont.setBold(true); // 设置字体加粗
        bigFont.setFontHeightInPoints((short) 22); // 设置字体大小为22号
        // 创建单元格样式
        CellStyle cellStyleBig = workbook.createCellStyle();
        cellStyleBig.setFont(bigFont); // 应用字体样式
        cellStyleBig.setAlignment(HorizontalAlignment.CENTER);
        return cellStyleBig;
    }

    public CellStyle getProjectCellStyle(Workbook workbook) {
        // 创建字体样式
        Font font = workbook.createFont();
        font.setColor(IndexedColors.GREEN.getIndex()); // 设置字体颜色为绿色
        font.setBold(true); // 设置字体加粗
        font.setFontHeightInPoints((short) 11); // 设置字体大小为11号
        // 创建单元格样式
        CellStyle cellStyle = workbook.createCellStyle();
        cellStyle.setFont(font); // 应用字体样式
        cellStyle.setAlignment(HorizontalAlignment.CENTER);
        return cellStyle;
    }
}
