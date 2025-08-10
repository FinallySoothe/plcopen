package com.open.controller;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.open.common.R;
import com.open.entity.DTO.ColDto;
import com.open.entity.DTO.ExcelDTO;
import com.open.entity.DTO.PassRateDTO;
import com.open.entity.DTO.TestProjectDTO;
import com.open.entity.PO.*;
import com.open.entity.VO.*;
import com.open.service.*;
import org.apache.poi.openxml4j.exceptions.InvalidFormatException;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collector;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/project")
public class TestProjectController {
    @Value("${phone}")
    private String phone;
    @Value("${email}")
    private String email;
    @Autowired
    private TestProjectService testProjectService;
    @Autowired
    private ProjectTypeService projectTypeService;
    @Autowired
    private ProjectTestColService projectTestColService;
    @Autowired
    private TestColService testColService;
    @Autowired
    private ItemChildShowService itemChildShowService;
    @Autowired
    private ItemChildRuleShowService itemChildRuleShowService;
    @Autowired
    private ProjectItemChildRuleShowService projectItemChildRuleShowService;
    @Autowired
    private ProjectItemChildShowService projectItemChildShowService;

    @GetMapping("/list")
    /**
     *
     * @param page 页数
     * @param pageSize 每页个数
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param testName 测试项目名
     * @param flag 0 待完成 ，1已完成
     * @return
     */
    public R<Page> list(int page, int pageSize, String startTime, String endTime, String testName, Integer flag) throws ParseException, ParseException {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd");
        Page<TestProject> pageInfo = new Page<>(page, pageSize);
        LambdaQueryWrapper<TestProject> queryWrapper = new LambdaQueryWrapper<>();
        if (flag != null) {
            queryWrapper.eq(TestProject::getFlag, flag);
        } else {
            queryWrapper.eq(TestProject::getFlag, 0);
        }
        if (testName != null) {
            queryWrapper.like(TestProject::getTestName, testName);
        }
        if (startTime != null && endTime != null) {
            Date start = simpleDateFormat.parse(startTime);
            Date end = simpleDateFormat.parse(endTime);
            String realEnd = simpleDateFormat.format(end);
            String realEndTime = realEnd + " 23:59:59";
            queryWrapper.ge(TestProject::getCreateTime, start);
            queryWrapper.le(TestProject::getCreateTime, realEndTime);
        }
        testProjectService.page(pageInfo, queryWrapper);
        Page<TestProjectVO> resultPage=new Page<>(page, pageSize);
        List<TestProjectVO> testProjectVOList=new ArrayList<>();
        List<TestProject> testProjects = pageInfo.getRecords();
        for (TestProject testProject : testProjects) {
            TestProjectVO testProjectVO=new TestProjectVO();
            BeanUtils.copyProperties(testProject,testProjectVO);
            if (testProjectVO.getActivateCategory().contains("BL")){
                LambdaQueryWrapper<TestCol> testColLambdaQueryWrapper=new LambdaQueryWrapper<>();
                testColLambdaQueryWrapper.eq(TestCol::getTestItem,"合规性测试 BL级测试");
                TestCol testCol = testColService.getOne(testColLambdaQueryWrapper);
                LambdaQueryWrapper<ProjectItemChildShow> projectItemChildShowLambdaQueryWrapper=new LambdaQueryWrapper<>();
                projectItemChildShowLambdaQueryWrapper.eq(ProjectItemChildShow::getProjectId,testProject.getId());
                LambdaQueryWrapper<ItemChildShow> itemChildShowLambdaQueryWrapper=new LambdaQueryWrapper<>();
                itemChildShowLambdaQueryWrapper.eq(ItemChildShow::getItemColId,testCol.getId());
                List<Integer> itemChildShowIds = itemChildShowService.list(itemChildShowLambdaQueryWrapper).stream().map(ItemChildShow::getId).collect(Collectors.toList());
                projectItemChildShowLambdaQueryWrapper.in(ProjectItemChildShow::getItemChildShowId,itemChildShowIds);
                List<ProjectItemChildShow> projectItemChildShows = projectItemChildShowService.list(projectItemChildShowLambdaQueryWrapper);
                List<Integer> projectItemChildShowItemIds = projectItemChildShows.stream().map(ProjectItemChildShow::getItemChildShowId).collect(Collectors.toList());
                LambdaQueryWrapper<ItemChildShow> childShowLambdaQueryWrapper=new LambdaQueryWrapper<>();
                childShowLambdaQueryWrapper.in(ItemChildShow::getId,projectItemChildShowItemIds);
                List<ItemChildShow> itemChildShows = itemChildShowService.list(childShowLambdaQueryWrapper);
                List<String> itemChildName = itemChildShows.stream().map(ItemChildShow::getItemChild).collect(Collectors.toList());
                testProjectVO.setBlSonCategories(itemChildName);
            }
            String activateCategory = testProject.getActivateCategory();
            String[] categories = activateCategory.split("，");
            List<String> activeCategories=new ArrayList<>();
            for (String category : categories) {
                if (!category.isEmpty()){
                    activeCategories.add(category);
                }
            }
            testProjectVO.setActiveCategories(activeCategories);
            testProjectVOList.add(testProjectVO);
        }
        resultPage.setRecords(testProjectVOList);
        resultPage.setTotal(pageInfo.getTotal());
        resultPage.setSize(pageInfo.getSize());
        resultPage.setCurrent(pageInfo.getCurrent());
        resultPage.setPages(pageInfo.getPages());
        return R.ok(resultPage);
    }

    @PostMapping("/addProject")
    public R<String> addProject(@RequestBody TestProjectDTO testProjectDTO) {
        TestProject testProject=new TestProject();
        BeanUtils.copyProperties(testProjectDTO,testProject);
        String[] categories = testProjectDTO.getCategories();
        String activeCategory="";
        for (int i=0;i<categories.length;i++) {
            if (i==(categories.length-1)){
                 activeCategory=activeCategory+categories[i];
            }else {
                 activeCategory=activeCategory+categories[i]+"，";
            }
        }
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        testProject.setCreateTime(simpleDateFormat.format(System.currentTimeMillis()));
        testProject.setFlag(0);
        testProject.setActivateCategory(activeCategory);
        if (testProject.getEmail() == null || testProject.getEmail().equals("")) {
            testProject.setEmail(email);
        }
        if (testProject.getPhone() == null || testProject.getPhone().equals("")) {
            testProject.setPhone(phone);
        }
        if (testProject.getTestName().isEmpty() || testProject.getSerialNumber().isEmpty() || testProject.getCompany().isEmpty() || testProject.getLaboratory().isEmpty()) {
            return R.fail("请填写完整信息");
        }
        testProjectService.save(testProject);
        LambdaQueryWrapper<TestProject> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(TestProject::getTestName, testProject.getTestName());
        queryWrapper.eq(TestProject::getSerialNumber, testProject.getSerialNumber());
        queryWrapper.eq(TestProject::getCompany, testProject.getCompany());
        queryWrapper.eq(TestProject::getLaboratory, testProject.getLaboratory());
        queryWrapper.eq(TestProject::getCreateTime, testProject.getCreateTime());
        TestProject projectAddUp = testProjectService.list(queryWrapper).get(0);
        List<String> BLAndCL=new ArrayList<>();
        List<String> categoriesUseAdd=new ArrayList<>();
        List<String> complianceRules=testProjectDTO.getComplianceRules();
        String[] childShowAboutBL={"IL语言合规性测试","ST语言合规性测试","LD语言合规性测试","FBD语言合规性测试","SFC语言合规性测试"};
        for (String category : categories) {
            if (category.contains("--")){
                BLAndCL.add(category.split("--")[1]);
            }else {
                categoriesUseAdd.add(category);
            }
        }
        if (!BLAndCL.isEmpty()){
            categoriesUseAdd.add("PLCopen合规性测试软件");
        }
        LambdaQueryWrapper<TestCol> testColLambdaQueryWrapper=new LambdaQueryWrapper<>();
        testColLambdaQueryWrapper.in(TestCol::getCategory,categoriesUseAdd);
        if (BLAndCL.size()==1) {
            String insertChildItem= Objects.equals(BLAndCL.get(0), "BL级测试") ? "合规性测试 CL级测试":"合规性测试 BL级测试";
            testColLambdaQueryWrapper.ne(TestCol::getTestItem,insertChildItem);

        }
        List<TestCol> colList = testColService.list(testColLambdaQueryWrapper);
        List<Integer> colListIds = colList.stream().map(TestCol::getId).collect(Collectors.toList());
        for (Integer colListId : colListIds) {
            ProjectTestCol projectTestCol=new ProjectTestCol();
            projectTestCol.setColId(colListId);
            projectTestCol.setProjectId(projectAddUp.getId());
            projectTestCol.setIsPassed(2);
            projectTestCol.setErrorInfo(null);
            projectTestColService.save(projectTestCol);
        }
        LambdaQueryWrapper<ItemChildShow> itemChildShowLambdaQueryWrapper=new LambdaQueryWrapper<>();
        List<String> notInList=getNotInChildShow(complianceRules,childShowAboutBL);
        if (!notInList.isEmpty()){
            itemChildShowLambdaQueryWrapper.notIn(ItemChildShow::getItemChild,notInList);
        }
        List<ItemChildShow> itemChildShows = itemChildShowService.list(itemChildShowLambdaQueryWrapper);
        List<Integer> itemChildIds = itemChildShows.stream().map(ItemChildShow::getId).collect(Collectors.toList());
        for (Integer itemChildId : itemChildIds) {
            ProjectItemChildShow projectItemChildShow = new ProjectItemChildShow();
            projectItemChildShow.setProjectId(projectAddUp.getId());
            projectItemChildShow.setItemChildShowId(itemChildId);
            projectItemChildShow.setIsPassed(2);
            projectItemChildShow.setErrorInfo(null);
            projectItemChildShowService.save(projectItemChildShow);
        }
        LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper=new LambdaQueryWrapper<>();
        itemChildRuleShowLambdaQueryWrapper.in(ItemChildRuleShow::getItemChildShowId,itemChildIds);
        List<ItemChildRuleShow> itemChildRuleShows = itemChildRuleShowService.list(itemChildRuleShowLambdaQueryWrapper);
        List<Integer> itemChildRuleIds = itemChildRuleShows.stream().map(ItemChildRuleShow::getId).collect(Collectors.toList());
        for (Integer itemChildRuleId : itemChildRuleIds) {
            ProjectItemChildRuleShow projectItemChildRuleShow = new ProjectItemChildRuleShow();
            projectItemChildRuleShow.setProjectId(projectAddUp.getId());
            projectItemChildRuleShow.setItemChildRuleShowId(itemChildRuleId);
            projectItemChildRuleShow.setIsPassed(2);
            projectItemChildRuleShow.setErrorInfo(null);
            projectItemChildRuleShowService.save(projectItemChildRuleShow);
        }

        return R.ok("添加成功");
    }

    private List<String> getNotInChildShow(List<String> complianceRules, String[] childShowAboutBL) {

        List<String> notInList=new ArrayList<>();
        for (String s : childShowAboutBL) {
            if (!complianceRules.contains(s)){
                notInList.add(s);
            }
        }
        return notInList;
    }

    @PutMapping("/updateProject")
    public R<String> updateProject(@RequestBody TestProjectDTO testProjectDTO) {
        TestProject projectAddUp=new TestProject();
        BeanUtils.copyProperties(testProjectDTO,projectAddUp);
        String[] categories = testProjectDTO.getCategories();
        String activateCategory="";
        for (String category : categories) {
            activateCategory=activateCategory+category+"，";
        }
        projectAddUp.setActivateCategory(activateCategory);
        testProjectService.updateById(projectAddUp);
        LambdaQueryWrapper<ProjectTestCol> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ProjectTestCol::getProjectId, projectAddUp.getId());
        List<ProjectTestCol> list = projectTestColService.list(queryWrapper);
        for (ProjectTestCol projectTestCol : list) {
            projectTestColService.removeById(projectTestCol.getId());
        }
        LambdaQueryWrapper<ProjectItemChildShow> projectItemChildShowLambdaQueryWrapper=new LambdaQueryWrapper<>();
        projectItemChildShowLambdaQueryWrapper.eq(ProjectItemChildShow::getProjectId,projectAddUp.getId());
        List<ProjectItemChildShow> projectItemChildShows = projectItemChildShowService.list(projectItemChildShowLambdaQueryWrapper);
        for (ProjectItemChildShow projectItemChildShow : projectItemChildShows) {
            projectItemChildShowService.removeById(projectItemChildShow.getId());
        }
        LambdaQueryWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaQueryWrapper=new LambdaQueryWrapper<>();
        projectItemChildRuleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId,projectAddUp.getId());
        List<ProjectItemChildRuleShow> projectItemChildRuleShows = projectItemChildRuleShowService.list(projectItemChildRuleShowLambdaQueryWrapper);
        for (ProjectItemChildRuleShow projectItemChildRuleShow : projectItemChildRuleShows) {
            projectItemChildRuleShowService.removeById(projectItemChildRuleShow.getId());
        }
        List<String> BLAndCL=new ArrayList<>();
        List<String> categoriesUseAdd=new ArrayList<>();
        List<String> complianceRules=testProjectDTO.getComplianceRules();
        String[] childShowAboutBL={"IL语言合规性测试","ST语言合规性测试","LD语言合规性测试","FBD语言合规性测试","SFC语言合规性测试"};
        for (String category : categories) {
            if (category.contains("--")){
                BLAndCL.add(category.split("--")[1]);
            }else {
                categoriesUseAdd.add(category);
            }
        }
        if (!BLAndCL.isEmpty()){
            categoriesUseAdd.add("PLCopen合规性测试软件");
        }
        LambdaQueryWrapper<TestCol> testColLambdaQueryWrapper=new LambdaQueryWrapper<>();
        testColLambdaQueryWrapper.in(TestCol::getCategory,categoriesUseAdd);
        if (BLAndCL.size()==1) {
            String insertChildItem= Objects.equals(BLAndCL.get(0), "BL级测试") ? "合规性测试 CL级测试":"合规性测试 BL级测试";
            testColLambdaQueryWrapper.ne(TestCol::getTestItem,insertChildItem);

        }
        List<TestCol> colList = testColService.list(testColLambdaQueryWrapper);
        List<Integer> colListIds = colList.stream().map(TestCol::getId).collect(Collectors.toList());
        for (Integer colListId : colListIds) {
            ProjectTestCol projectTestCol=new ProjectTestCol();
            projectTestCol.setColId(colListId);
            projectTestCol.setProjectId(projectAddUp.getId());
            projectTestCol.setIsPassed(2);
            projectTestCol.setErrorInfo(null);
            projectTestColService.save(projectTestCol);
        }
        LambdaQueryWrapper<ItemChildShow> itemChildShowLambdaQueryWrapper=new LambdaQueryWrapper<>();
        List<String> notInList=getNotInChildShow(complianceRules,childShowAboutBL);
        if (!notInList.isEmpty()){
            itemChildShowLambdaQueryWrapper.notIn(ItemChildShow::getItemChild,notInList);
        }
        List<ItemChildShow> itemChildShows = itemChildShowService.list(itemChildShowLambdaQueryWrapper);
        List<Integer> itemChildIds = itemChildShows.stream().map(ItemChildShow::getId).collect(Collectors.toList());
        for (Integer itemChildId : itemChildIds) {
            ProjectItemChildShow projectItemChildShow = new ProjectItemChildShow();
            projectItemChildShow.setProjectId(projectAddUp.getId());
            projectItemChildShow.setItemChildShowId(itemChildId);
            projectItemChildShow.setIsPassed(2);
            projectItemChildShow.setErrorInfo(null);
            projectItemChildShowService.save(projectItemChildShow);
        }
        LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper=new LambdaQueryWrapper<>();
        itemChildRuleShowLambdaQueryWrapper.in(ItemChildRuleShow::getItemChildShowId,itemChildIds);
        List<ItemChildRuleShow> itemChildRuleShows = itemChildRuleShowService.list(itemChildRuleShowLambdaQueryWrapper);
        List<Integer> itemChildRuleIds = itemChildRuleShows.stream().map(ItemChildRuleShow::getId).collect(Collectors.toList());
        for (Integer itemChildRuleId : itemChildRuleIds) {
            ProjectItemChildRuleShow projectItemChildRuleShow = new ProjectItemChildRuleShow();
            projectItemChildRuleShow.setProjectId(projectAddUp.getId());
            projectItemChildRuleShow.setItemChildRuleShowId(itemChildRuleId);
            projectItemChildRuleShow.setIsPassed(2);
            projectItemChildRuleShow.setErrorInfo(null);
            projectItemChildRuleShowService.save(projectItemChildRuleShow);
        }
        return R.ok("修改成功");
    }

    @DeleteMapping("/deleteProject/{id}")
    public R<String> deleteProject(@PathVariable Integer id) {
        LambdaQueryWrapper<ProjectTestCol> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ProjectTestCol::getProjectId, id);
        List<ProjectTestCol> list = projectTestColService.list(queryWrapper);
        for (ProjectTestCol projectTestCol : list) {
            projectTestColService.removeById(projectTestCol.getId());
        }
        LambdaQueryWrapper<ProjectItemChildShow> projectItemChildShowLambdaQueryWrapper=new LambdaQueryWrapper<>();
        projectItemChildShowLambdaQueryWrapper.eq(ProjectItemChildShow::getProjectId,id);
        List<ProjectItemChildShow> projectItemChildShows = projectItemChildShowService.list(projectItemChildShowLambdaQueryWrapper);
        for (ProjectItemChildShow projectItemChildShow : projectItemChildShows) {
            projectItemChildShowService.removeById(projectItemChildShow.getId());
        }
        LambdaQueryWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaQueryWrapper=new LambdaQueryWrapper<>();
        projectItemChildRuleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId,id);
        List<ProjectItemChildRuleShow> projectItemChildRuleShows = projectItemChildRuleShowService.list(projectItemChildRuleShowLambdaQueryWrapper);
        for (ProjectItemChildRuleShow projectItemChildRuleShow : projectItemChildRuleShows) {
            projectItemChildRuleShowService.removeById(projectItemChildRuleShow.getId());
        }
        testProjectService.removeById(id);
        return R.ok("删除成功");
    }

    @GetMapping("/getAllType")
    public R<List<ProjectType>> getAllType() {
        List<ProjectType> projectTypes = projectTypeService.list();
        return R.ok(projectTypes);
    }

    @PutMapping("/updateExeclData")
    public R<String> updateExeclData(@RequestBody ExcelDTO excelDTO) {
        TestProject testProject = excelDTO.getTestProject();
        testProject.setFlag(1);
        testProjectService.updateById(testProject);
        for (ColDto colDto : excelDTO.getColDtos()) {
            if (colDto.getItemChildRule() != null) {
                Integer flag = 0;
                if (colDto.getTestResult().equals("已通过")) {
                    flag = 1;
                }
                LambdaQueryWrapper<ItemChildRuleShow> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(ItemChildRuleShow::getItemChildRuleSerial, colDto.getSerialNumber());
                ItemChildRuleShow itemChildRuleShow = itemChildRuleShowService.list(queryWrapper).get(0);
                Integer itemChildRuleShowId = itemChildRuleShow.getId();
                LambdaQueryWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                projectItemChildRuleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getItemChildRuleShowId, itemChildRuleShowId);
                projectItemChildRuleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId, testProject.getId());
                ProjectItemChildRuleShow projectItemChildRuleShow = projectItemChildRuleShowService.getOne(projectItemChildRuleShowLambdaQueryWrapper);
                projectItemChildRuleShow.setIsPassed(flag);
                projectItemChildRuleShow.setErrorInfo(colDto.getErrorInfo());
                projectItemChildRuleShowService.updateById(projectItemChildRuleShow);
            } else if (colDto.getItemChild() != null) {
                Integer flag = 0;
                if (colDto.getTestResult().equals("已通过")) {
                    flag = 1;
                }
                LambdaQueryWrapper<ItemChildShow> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(ItemChildShow::getItemChildSerial, colDto.getSerialNumber());
                ItemChildShow itemChildShow = itemChildShowService.list(queryWrapper).get(0);
                Integer itemChildShowId = itemChildShow.getId();
                LambdaQueryWrapper<ProjectItemChildShow> projectItemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                projectItemChildShowLambdaQueryWrapper.eq(ProjectItemChildShow::getItemChildShowId, itemChildShowId);
                projectItemChildShowLambdaQueryWrapper.eq(ProjectItemChildShow::getProjectId, testProject.getId());
                ProjectItemChildShow projectItemChildShow = projectItemChildShowService.getOne(projectItemChildShowLambdaQueryWrapper);
                projectItemChildShow.setIsPassed(flag);
                projectItemChildShow.setErrorInfo(colDto.getErrorInfo());
                projectItemChildShowService.updateById(projectItemChildShow);
            } else if (colDto.getTestItem() != null) {
                Integer flag = 0;
                if (colDto.getTestResult().equals("已通过")) {
                    flag = 1;
                }
                LambdaQueryWrapper<TestCol> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(TestCol::getSerialNumber, colDto.getSerialNumber());
                TestCol testCol = testColService.list(queryWrapper).get(0);
                Integer testColId = testCol.getId();
                LambdaQueryWrapper<ProjectTestCol> projectTestColLambdaQueryWrapper = new LambdaQueryWrapper<>();
                projectTestColLambdaQueryWrapper.eq(ProjectTestCol::getColId, testColId);
                projectTestColLambdaQueryWrapper.eq(ProjectTestCol::getProjectId, testProject.getId());
                ProjectTestCol projectTestCol = projectTestColService.list(projectTestColLambdaQueryWrapper).get(0);
                projectTestCol.setIsPassed(flag);
                projectTestCol.setErrorInfo(colDto.getErrorInfo());
                projectTestColService.updateById(projectTestCol);
            }
        }
        return R.ok("修改成功");
    }

    @GetMapping("/getAllCol/{id}")
    public R<ExcleVO> getAllCol(@PathVariable Integer id) throws ExecutionException, InterruptedException {

        ExcleVO excleVO = new ExcleVO();
        //获取测试通过表格
        List<ColDto> testShowTable = testColService.getTestShowTable(id);
        excleVO.setColDtos(testShowTable);
        TestProject testProject = testProjectService.getById(id);
        excleVO.setTestProject(testProject);
        //测试通过条数
        int testPassNum = 0;
        //测试不通过条数
        int testNotPassNum = 0;
        //测试通过占比
        double testPassRate = 0;
        //测试不通过占比
        double testNotPassRate = 0;
        //测试通过率
        double testRate = 0;
        for (ColDto colDto : testShowTable) {
            if (colDto.getTestResult().equals("已通过")) {
                testPassNum++;
            } else {
                testNotPassNum++;
            }
        }
        testPassRate = (testPassNum * 100) / (testPassNum + testNotPassNum);
        testNotPassRate = (testNotPassNum * 100) / (testPassNum + testNotPassNum);
        testRate = testPassRate;
        //List<String> activateCategories=getCategoryByProjectId(id);
        List<PassRateDTO> passRateDTOS = getTestColPassRateList(id);
        excleVO.setTestPassNum(testPassNum);
        excleVO.setTestNotPassNum(testNotPassNum);
        excleVO.setTestPassRate(testPassRate + "%");
        excleVO.setTestNotPassRate(testNotPassRate + "%");
        excleVO.setTestRate(testRate + "%");
        excleVO.setActivateCategory(testProject.getActivateCategory());
        excleVO.setPassRateDTOS(passRateDTOS);
        return R.ok(excleVO);
    }

    private List<PassRateDTO> getTestColPassRateList(Integer id) {
        List<PassRateDTO> passRateDTOS=new ArrayList<>();
        PassRateDTO basePassRateDTO=getOnePassRateDTO(id,"PLC基础功能测试软件");
        if (basePassRateDTO.getColNum()!=0){
            basePassRateDTO.setColName("PLC基础功能测试软件");
            passRateDTOS.add(basePassRateDTO);
        }
        PassRateDTO blPassRateDTO=getOnePassRateDTO(id,"合规性测试BL级测试");
        if (blPassRateDTO.getColNum()!=0){
            blPassRateDTO.setColName("合规性测试BL级测试");
            passRateDTOS.add(blPassRateDTO);
        }
        PassRateDTO clPassRateDTO=getOnePassRateDTO(id,"合规性测试CL级测试");
        if (clPassRateDTO.getColNum()!=0){
           clPassRateDTO.setColName("合规性测试CL级测试");
           passRateDTOS.add(clPassRateDTO);
        }
        PassRateDTO codePassRateDTO=getOnePassRateDTO(id,"PLC自动代码生成标准测试软件");
        if (codePassRateDTO.getColNum()!=0){
            codePassRateDTO.setColName("PLC自动代码生成标准测试软件");
            passRateDTOS.add(codePassRateDTO);
        }
        PassRateDTO powerPassRateDTO=getOnePassRateDTO(id,"电气控制标准化测试软件");
        if (powerPassRateDTO.getColNum()!=0){
            powerPassRateDTO.setColName("电气控制标准化测试软件");
            passRateDTOS.add(powerPassRateDTO);
        }
        return passRateDTOS;
    }


    private List<String> getCategoryByProjectId(Integer id) {
        LambdaQueryWrapper<ProjectTestCol> projectTestColLambdaQueryWrapper=new LambdaQueryWrapper<>();
        projectTestColLambdaQueryWrapper.eq(ProjectTestCol::getProjectId,id);
        List<Integer> colIds = projectTestColService.list(projectTestColLambdaQueryWrapper).stream().map(ProjectTestCol::getColId).collect(Collectors.toList());
        LambdaQueryWrapper<TestCol> testColLambdaQueryWrapper=new LambdaQueryWrapper<>();
        testColLambdaQueryWrapper.in(TestCol::getId,colIds).groupBy(TestCol::getCategory).select(TestCol::getCategory);
        return testColService.list(testColLambdaQueryWrapper).stream().map(TestCol::getCategory).collect(Collectors.toList());
    }

    @GetMapping("/downloadExcel/{id}")
    public List<ColDto> downloadExcel(@PathVariable Integer id, HttpServletResponse response) throws IOException, InvalidFormatException, InvalidFormatException, ExecutionException, InterruptedException {
        //获取测试通过表格
        List<ColDto> testShowTable = testColService.getTestShowTable(id);
        return testShowTable;
//        //测试通过条数
//        int testPassNum = 0;
//        //测试不通过条数
//        int testNotPassNum = 0;
//        //测试通过率
//        float testRate = 0.00f;
//        for (ColDto colDto : testShowTable) {
//            if (colDto.getTestResult().equals("已通过")) {
//                testPassNum++;
//            } else {
//                testNotPassNum++;
//            }
//        }
//        //测试通过占比
//        float testPassRate = (float) (testPassNum * 100.00f) / (testPassNum + testNotPassNum);
//        //测试不通过占比
//        float testNotPassRate = (float)(testNotPassNum * 100.00f) / (testPassNum + testNotPassNum);
//        testRate = testPassRate;
//        Map<String, PassRateDTO> testColRateMap=getTestColPassRateMap(id);
//        //获取测试项目信息
//        TestProject testProject = testProjectService.getById(id);
//        String activateCategory=testProject.getActivateCategory();
//        testProjectService.downLoadExcel(response, testProject, testShowTable, testPassNum, testNotPassNum, testRate, testNotPassRate, testPassRate,activateCategory,testColRateMap);
    }

    private Map<String, PassRateDTO> getTestColPassRateMap(Integer id) {
        Map<String,PassRateDTO> testColRateMap=new HashMap<>();
        PassRateDTO basePassRateDTO=getOnePassRateDTO(id,"PLC基础功能测试软件");
        if (basePassRateDTO.getColNum()!=0){
            testColRateMap.put("PLC基础功能测试软件",basePassRateDTO);
        }
        PassRateDTO blPassRateDTO=getOnePassRateDTO(id,"合规性测试BL级测试");
        if (blPassRateDTO.getColNum()!=0){
            testColRateMap.put("合规性测试BL级测试",blPassRateDTO);
        }
        PassRateDTO clPassRateDTO=getOnePassRateDTO(id,"合规性测试CL级测试");
        if (clPassRateDTO.getColNum()!=0){
            testColRateMap.put("合规性测试CL级测试",clPassRateDTO);
        }
        PassRateDTO codePassRateDTO=getOnePassRateDTO(id,"PLC自动代码生成标准测试软件");
        if (codePassRateDTO.getColNum()!=0){
            testColRateMap.put("PLC自动代码生成标准测试软件",codePassRateDTO);
        }
        PassRateDTO powerPassRateDTO=getOnePassRateDTO(id,"电气控制标准化测试软件");
        if (powerPassRateDTO.getColNum()!=0){
            testColRateMap.put("电气控制标准化测试软件",powerPassRateDTO);
        }
        return testColRateMap;
    }

    private PassRateDTO getOnePassRateDTO(Integer id, String testColName) {
        PassRateDTO passRateDTO=new PassRateDTO();
        List<ColDto> testShowTable=testColService.getTestShowTableWithCategory(id,testColName);
        long passNum = testShowTable.stream().filter(testCol -> testCol.getTestResult().equals("已通过")).count();
        long failNum = testShowTable.stream().filter(testCol -> testCol.getTestResult().equals("不通过")).count();
        int colNum=testShowTable.size();
        passRateDTO.setPassNum((int) passNum);
        passRateDTO.setFailNum((int) failNum);
        passRateDTO.setColNum(colNum);
        if (colNum==0){
            passRateDTO.setPassRate("0%");
        }else {
            passRateDTO.setPassRate(String.format("%.1f",(passNum*100.00f)/colNum)+"%");
        }
        return passRateDTO;
    }

}
