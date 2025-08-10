package com.open.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.open.entity.CacheBean.TaskBean;
import com.open.entity.CacheBean.TestColBean;
import com.open.entity.DTO.ColDto;
import com.open.entity.DTO.IsPassDTO;
import com.open.entity.DTO.TestInsertDTO;
import com.open.entity.DTO.TestUpdataDTO;
import com.open.entity.PO.*;
import com.open.entity.ThreadBean.ReadColDtoThread;
import com.open.entity.VO.*;
import com.open.mapper.*;
import com.open.service.TestColService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class TestColServiceImpl extends ServiceImpl<TestColMapper, TestCol> implements TestColService {
    @Autowired
    private RedisTemplate<String,Object> redisTemplate;
    @Autowired
    private TaskBean taskBean;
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
    @Autowired
    private TestColBean testColBean;
    private final ReentrantLock lock = new ReentrantLock();

    @Override
    public Page<TestVO> getTestCols(int page, int size, String category, Integer projectId) {
        TestVO testVO = new TestVO();
        TestProject testProject = testProjectMapper.selectById(projectId);
        ProjectVO projectVO = new ProjectVO();
        BeanUtils.copyProperties(testProject, projectVO);
        projectVO.setSerial_number(testProject.getSerialNumber());
        testVO.setProjectVOS(projectVO);
        // 从缓存获取
        List<TestColVO> cacheData;
        Object data = redisTemplate.opsForHash().get("plcopen:test:col", projectId.toString());
        if (data == null) {
            lock.lock();
            try {
                Object doubleData = redisTemplate.opsForHash().get("plcopen:test:col", projectId.toString());
                if (doubleData == null) {
                    Map<Integer, List<TestColVO>> testColsCache = testColBean.buildTestColsCache();
                    cacheData = testColsCache.get(projectId);
                } else {
                    cacheData = (List<TestColVO>) doubleData;
                }
            } finally {
                lock.unlock();
            }
        } else {
            cacheData = (List<TestColVO>) data;
        }

        // 按 category 过滤
        List<TestColVO> filteredList = cacheData.stream()
                .filter(testColVO -> category.equals(testColVO.getCategory()))
                .collect(Collectors.toList());

        // 分页计算
        int total = filteredList.size();
        int fromIndex = (page - 1) * size;
        int toIndex = Math.min(fromIndex + size, total);

        List<TestColVO> pageList;
        if (fromIndex >= total) {
            pageList = Collections.emptyList();
        } else {
            pageList = filteredList.subList(fromIndex, toIndex);
        }
        // 构造返回对象
        testVO.setTestColVOS(pageList);
        Page<TestVO> resultPage = new Page<>(page, size, total);
        resultPage.setRecords(Collections.singletonList(testVO));
        return resultPage;
    }

    @Override
    public TestDetailVO getDetails(Integer colId, Integer childId, Integer ruleId, Integer projectId) {
        TestDetailVO testDetailVO = new TestDetailVO();
        if (projectId == null) {
            if (colId != null) {
                String testItem = testColMapper.selectById(colId).getTestItem();
                String description = testColMapper.selectById(colId).getDescription();
                String example = testColMapper.selectById(colId).getExample();
                LambdaQueryWrapper<ItemChildShow> childWrapper = new LambdaQueryWrapper<>();
                childWrapper.eq(ItemChildShow::getItemColId, colId);
                childWrapper.eq(ItemChildShow::getIsCommon, 1);
                List<ItemChildShow> itemChildShows = itemChildShowMapper.selectList(childWrapper);
                List<String> itemChild = new ArrayList<>();
                if (itemChildShows != null) {
                    itemChild = itemChildShows.stream()
                            .map(ItemChildShow::getItemChild)
                            .distinct()
                            .collect(Collectors.toList());
                }
                List<Integer> itemChildIds = new ArrayList<>();
                if (itemChildShows != null) {
                    itemChildIds = itemChildShows.stream()
                            .map(ItemChildShow::getId)
                            .distinct()
                            .collect(Collectors.toList());
                }
                List<String> itemChildRule = new ArrayList<>();
                if (!itemChildIds.isEmpty()) {
                    LambdaQueryWrapper<ItemChildRuleShow> ruleWrapper = new LambdaQueryWrapper<>();
                    ruleWrapper.in(ItemChildRuleShow::getItemChildShowId, itemChildIds);
                    ruleWrapper.eq(ItemChildRuleShow::getIsCommon, 1);
                    List<ItemChildRuleShow> itemChildRuleShows = itemChildRuleShowMapper.selectList(ruleWrapper);
                    if (itemChildRuleShows != null) {
                        itemChildRule = itemChildRuleShows.stream()
                                .map(ItemChildRuleShow::getItemChildRule)
                                .distinct()
                                .collect(Collectors.toList());
                    }
                }

                testDetailVO.setTestItem(testItem);
                testDetailVO.setDescription(description);
                testDetailVO.setExample(example);
                testDetailVO.setItemChild(itemChild);
                testDetailVO.setItemChildRule(itemChildRule);
                return testDetailVO;
            } else if (childId != null) {
                LambdaQueryWrapper<ItemChildShow> childWrapper = new LambdaQueryWrapper<>();
                childWrapper.eq(ItemChildShow::getId, childId);
                childWrapper.eq(ItemChildShow::getIsCommon, 1);
                List<String> itemChild = new ArrayList<>();
                List<String> itemChildRule = new ArrayList<>();
                String testItem = null;
                String description = null;
                String example = null;
                ItemChildShow itemChildShow = itemChildShowMapper.selectOne(childWrapper);
                if (itemChildShow != null) {
                    itemChild.add(itemChildShow.getItemChild());
                    int itemColId = itemChildShow.getItemColId();
                    testItem = testColMapper.selectById(itemColId).getTestItem();
                    description = itemChildShow.getDescription();
                    example = itemChildShow.getExample();
                    LambdaQueryWrapper<ItemChildRuleShow> ruleWrapper = new LambdaQueryWrapper<>();
                    ruleWrapper.eq(ItemChildRuleShow::getItemChildShowId, childId);
                    ruleWrapper.eq(ItemChildRuleShow::getIsCommon, 1);
                    List<ItemChildRuleShow> itemChildRuleShows = itemChildRuleShowMapper.selectList(ruleWrapper);
                    if (itemChildRuleShows != null) {
                        itemChildRule = itemChildRuleShows.stream()
                                .map(ItemChildRuleShow::getItemChildRule)
                                .distinct()
                                .collect(Collectors.toList());
                    }
                }
                testDetailVO.setTestItem(testItem);
                testDetailVO.setDescription(description);
                testDetailVO.setExample(example);
                testDetailVO.setItemChild(itemChild);
                testDetailVO.setItemChildRule(itemChildRule);
                return testDetailVO;
            } else if (ruleId != null) {
                LambdaQueryWrapper<ItemChildRuleShow> ruleWrapper = new LambdaQueryWrapper<>();
                ruleWrapper.eq(ItemChildRuleShow::getId, ruleId);
                ruleWrapper.eq(ItemChildRuleShow::getIsCommon, 1);
                List<String> itemChild = new ArrayList<>();
                List<String> itemChildRule = new ArrayList<>();
                String testItem = null;
                String description = null;
                String example = null;
                ItemChildRuleShow itemChildRuleShow = itemChildRuleShowMapper.selectOne(ruleWrapper);
                if (itemChildRuleShow != null) {
                    itemChildRule.add(itemChildRuleShow.getItemChildRule());
                    int childid = itemChildRuleShow.getItemChildShowId();
                    LambdaQueryWrapper<ItemChildShow> childWrapper = new LambdaQueryWrapper<>();
                    childWrapper.eq(ItemChildShow::getId, childid);
                    itemChild.add(itemChildShowMapper.selectById(childid).getItemChild());
                    int itemColId = itemChildShowMapper.selectById(childid).getItemColId();
                    testItem = testColMapper.selectById(itemColId).getTestItem();
                    description = itemChildRuleShow.getDescription();
                    example = itemChildRuleShow.getExample();
                }
                testDetailVO.setTestItem(testItem);
                testDetailVO.setDescription(description);
                testDetailVO.setExample(example);
                testDetailVO.setItemChild(itemChild);
                testDetailVO.setItemChildRule(itemChildRule);
                return testDetailVO;
            }
        } else {
            if (colId != null) {
                LambdaQueryWrapper<ProjectTestCol> projectTestColWrapper = new LambdaQueryWrapper<>();
                projectTestColWrapper.eq(ProjectTestCol::getProjectId, projectId);
                List<Integer> cid = projectTestColMapper.selectList(projectTestColWrapper).stream()
                        .map(ProjectTestCol::getColId)
                        .distinct()
                        .collect(Collectors.toList());
                if (!cid.isEmpty() && cid.contains(colId)) {
                    String testItem = testColMapper.selectById(colId).getTestItem();
                    String description = testColMapper.selectById(colId).getDescription();
                    String example = testColMapper.selectById(colId).getExample();
                    testDetailVO.setTestItem(testItem);
                    testDetailVO.setDescription(description);
                    testDetailVO.setExample(example);
                    LambdaQueryWrapper<ProjectItemChildShow> childShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    childShowLambdaQueryWrapper.eq(ProjectItemChildShow::getProjectId, projectId);
                    List<ProjectItemChildShow> projectItemChildShows = projectItemChildShowMapper.selectList(childShowLambdaQueryWrapper);
                    List<Integer> childid = projectItemChildShows.stream()
                            .map(ProjectItemChildShow::getItemChildShowId)
                            .distinct()
                            .collect(Collectors.toList());
                    if (!childid.isEmpty()) {
                        List<String> itemChild = new ArrayList<>();
                        LambdaQueryWrapper<ItemChildShow> childWrapper = new LambdaQueryWrapper<>();
                        childWrapper.in(ItemChildShow::getId, childid);
                        childWrapper.eq(ItemChildShow::getItemColId, colId);
                        List<ItemChildShow> itemChildShows = itemChildShowMapper.selectList(childWrapper);
                        if (itemChildShows != null) {
                            itemChild = itemChildShows.stream()
                                    .map(ItemChildShow::getItemChild)
                                    .distinct()
                                    .collect(Collectors.toList());
                        }
                        testDetailVO.setItemChild(itemChild);
                        List<Integer> itemChildIds = new ArrayList<>();
                        if (itemChildShows != null) {
                            itemChildIds = itemChildShows.stream()
                                    .map(ItemChildShow::getId)
                                    .distinct()
                                    .collect(Collectors.toList());
                        }
                        LambdaQueryWrapper<ProjectItemChildRuleShow> ruleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                        ruleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId);
                        List<ProjectItemChildRuleShow> projectItemRuleShows = projectItemChildRuleShowMapper.selectList(ruleShowLambdaQueryWrapper);
                        List<Integer> ruleid = projectItemRuleShows.stream()
                                .map(ProjectItemChildRuleShow::getItemChildRuleShowId)
                                .distinct()
                                .collect(Collectors.toList());
                        List<String> itemChildRule = new ArrayList<>();
                        if (!ruleid.isEmpty() && !itemChildIds.isEmpty()) {
                            LambdaQueryWrapper<ItemChildRuleShow> ruleWrapper = new LambdaQueryWrapper<>();
                            ruleWrapper.in(ItemChildRuleShow::getId, ruleid)
                                    .in(ItemChildRuleShow::getItemChildShowId, itemChildIds);
                            List<ItemChildRuleShow> itemChildRuleShows = itemChildRuleShowMapper.selectList(ruleWrapper);
                            if (itemChildRuleShows != null) {
                                itemChildRule = itemChildRuleShows.stream()
                                        .map(ItemChildRuleShow::getItemChildRule)
                                        .distinct()
                                        .collect(Collectors.toList());
                            }
                            testDetailVO.setItemChildRule(itemChildRule);
                            return testDetailVO;
                        }
                        testDetailVO.setItemChildRule(itemChildRule);
                        return testDetailVO;
                    }
                }
                return testDetailVO;
            } else if (childId != null) {
                LambdaQueryWrapper<ProjectItemChildShow> childShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                childShowLambdaQueryWrapper.eq(ProjectItemChildShow::getProjectId, projectId);
                List<ProjectItemChildShow> projectItemChildShows = projectItemChildShowMapper.selectList(childShowLambdaQueryWrapper);
                List<Integer> childid = projectItemChildShows.stream()
                        .map(ProjectItemChildShow::getItemChildShowId)
                        .distinct()
                        .collect(Collectors.toList());
                if (!childid.isEmpty() && childid.contains(childId)) {
                    LambdaQueryWrapper<ItemChildShow> childWrapper = new LambdaQueryWrapper<>();
                    childWrapper.eq(ItemChildShow::getId, childId);
                    List<String> itemChild = new ArrayList<>();
                    List<String> itemChildRule = new ArrayList<>();
                    String testItem = null;
                    String description = null;
                    String example = null;
                    ItemChildShow itemChildShow = itemChildShowMapper.selectOne(childWrapper);
                    if (itemChildShow != null) {
                        itemChild.add(itemChildShow.getItemChild());
                        int itemColId = itemChildShow.getItemColId();
                        testItem = testColMapper.selectById(itemColId).getTestItem();
                        description = itemChildShow.getDescription();
                        example = itemChildShow.getExample();
                        testDetailVO.setTestItem(testItem);
                        testDetailVO.setDescription(description);
                        testDetailVO.setExample(example);
                        testDetailVO.setItemChild(itemChild);
                        LambdaQueryWrapper<ProjectItemChildRuleShow> ruleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                        ruleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId);
                        List<ProjectItemChildRuleShow> projectItemRuleShows = projectItemChildRuleShowMapper.selectList(ruleShowLambdaQueryWrapper);
                        List<Integer> ruleid = projectItemRuleShows.stream()
                                .map(ProjectItemChildRuleShow::getItemChildRuleShowId)
                                .distinct()
                                .collect(Collectors.toList());
                        if (!ruleid.isEmpty()) {
                            LambdaQueryWrapper<ItemChildRuleShow> ruleWrapper = new LambdaQueryWrapper<>();
                            ruleWrapper.in(ItemChildRuleShow::getId, ruleid)
                                    .eq(ItemChildRuleShow::getItemChildShowId, childId);
                            List<ItemChildRuleShow> itemChildRuleShows = itemChildRuleShowMapper.selectList(ruleWrapper);
                            if (itemChildRuleShows != null) {
                                itemChildRule = itemChildRuleShows.stream()
                                        .map(ItemChildRuleShow::getItemChildRule)
                                        .distinct()
                                        .collect(Collectors.toList());
                            }
                            testDetailVO.setItemChildRule(itemChildRule);
                            return testDetailVO;
                        }
                        testDetailVO.setItemChildRule(itemChildRule);
                        return testDetailVO;
                    }
                }
                return testDetailVO;
            } else if (ruleId != null) {
                LambdaQueryWrapper<ProjectItemChildRuleShow> ruleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                ruleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId);
                List<ProjectItemChildRuleShow> projectItemRuleShows = projectItemChildRuleShowMapper.selectList(ruleShowLambdaQueryWrapper);
                List<Integer> ruleid = projectItemRuleShows.stream()
                        .map(ProjectItemChildRuleShow::getItemChildRuleShowId)
                        .distinct()
                        .collect(Collectors.toList());
                if (!ruleid.isEmpty() && ruleid.contains(ruleId)) {
                    LambdaQueryWrapper<ItemChildRuleShow> ruleWrapper = new LambdaQueryWrapper<>();
                    ruleWrapper.eq(ItemChildRuleShow::getId, ruleId);
                    List<String> itemChild = new ArrayList<>();
                    List<String> itemChildRule = new ArrayList<>();
                    String testItem = null;
                    String description = null;
                    String example = null;
                    ItemChildRuleShow itemChildRuleShow = itemChildRuleShowMapper.selectOne(ruleWrapper);
                    if (itemChildRuleShow != null) {
                        itemChildRule.add(itemChildRuleShow.getItemChildRule());
                        int childid = itemChildRuleShow.getItemChildShowId();
                        LambdaQueryWrapper<ItemChildShow> childWrapper = new LambdaQueryWrapper<>();
                        childWrapper.eq(ItemChildShow::getId, childid);
                        itemChild.add(itemChildShowMapper.selectById(childid).getItemChild());
                        int itemColId = itemChildShowMapper.selectById(childid).getItemColId();
                        testItem = testColMapper.selectById(itemColId).getTestItem();
                        description = itemChildRuleShow.getDescription();
                        example = itemChildRuleShow.getExample();
                    }
                    testDetailVO.setTestItem(testItem);
                    testDetailVO.setDescription(description);
                    testDetailVO.setExample(example);
                    testDetailVO.setItemChild(itemChild);
                    testDetailVO.setItemChildRule(itemChildRule);
                    return testDetailVO;
                }

            }
        }
        return testDetailVO;
    }

    @Override
    public ResultVO updateTest(TestUpdataDTO testUpdataDTO) {
        if (testUpdataDTO.getColId() != null) {
            LambdaQueryWrapper<TestCol> testColLambdaQueryWrapper = new LambdaQueryWrapper<>();
            testColLambdaQueryWrapper.eq(TestCol::getId, testUpdataDTO.getColId());
            TestCol testCol = testColMapper.selectOne(testColLambdaQueryWrapper);
            if (testCol != null) {
                LambdaUpdateWrapper<TestCol> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                lambdaUpdateWrapper.eq(TestCol::getId, testUpdataDTO.getColId());
                boolean needsUpdate = false;
                if (testUpdataDTO.getDescription() != null) {
                    lambdaUpdateWrapper.set(TestCol::getDescription, testUpdataDTO.getDescription());
                    needsUpdate = true;
                }
                if (testUpdataDTO.getExample() != null) {
                    lambdaUpdateWrapper.set(TestCol::getExample, testUpdataDTO.getExample());
                    needsUpdate = true;
                }
                if (needsUpdate) {
                    int i = testColMapper.update(testCol, lambdaUpdateWrapper);
                    if (i > 0) {
                        return new ResultVO(true, "修改成功");
                    }
                } else {
                    return new ResultVO(false, "没有需要修改的内容");
                }
            } else {
                return new ResultVO(false, "记录未找到");
            }
        }
        if (testUpdataDTO.getChildId() != null) {
            LambdaQueryWrapper<ItemChildShow> itemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
            itemChildShowLambdaQueryWrapper.eq(ItemChildShow::getId, testUpdataDTO.getChildId());
            ItemChildShow itemChild = itemChildShowMapper.selectOne(itemChildShowLambdaQueryWrapper);
            if (itemChild != null) {
                LambdaUpdateWrapper<ItemChildShow> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                lambdaUpdateWrapper.eq(ItemChildShow::getId, testUpdataDTO.getChildId());
                boolean needsUpdate = false;
                if (testUpdataDTO.getDescription() != null) {
                    lambdaUpdateWrapper.set(ItemChildShow::getDescription, testUpdataDTO.getDescription());
                    needsUpdate = true;
                }
                if (testUpdataDTO.getExample() != null) {
                    lambdaUpdateWrapper.set(ItemChildShow::getExample, testUpdataDTO.getExample());
                    needsUpdate = true;
                }
                if (needsUpdate) {
                    int i = itemChildShowMapper.update(itemChild, lambdaUpdateWrapper);
                    if (i > 0) {
                        return new ResultVO(true, "修改成功");
                    }
                } else {
                    return new ResultVO(false, "没有需要修改的内容");
                }
            } else {
                return new ResultVO(false, "记录未找到");
            }
        }
        if (testUpdataDTO.getRuleId() != null) {
            LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
            itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getId, testUpdataDTO.getRuleId());
            ItemChildRuleShow itemChildRuleShow = itemChildRuleShowMapper.selectOne(itemChildRuleShowLambdaQueryWrapper);
            if (itemChildRuleShow != null) {
                LambdaUpdateWrapper<ItemChildRuleShow> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                lambdaUpdateWrapper.eq(ItemChildRuleShow::getId, testUpdataDTO.getRuleId());
                boolean needsUpdate = false;
                if (testUpdataDTO.getDescription() != null) {
                    lambdaUpdateWrapper.set(ItemChildRuleShow::getDescription, testUpdataDTO.getDescription());
                    needsUpdate = true;

                }
                //
                if (testUpdataDTO.getExample() != null) {
                    lambdaUpdateWrapper.set(ItemChildRuleShow::getExample, testUpdataDTO.getExample());
                    needsUpdate = true;

                }
                if (needsUpdate) {
                    int i = itemChildRuleShowMapper.update(itemChildRuleShow, lambdaUpdateWrapper);
                    if (i > 0) {
                        return new ResultVO(true, "修改成功");
                    }
                } else {
                    return new ResultVO(false, "没有需要修改的内容");
                }
            }
        } else {
            return new ResultVO(false, "记录未找到");
        }
        return new ResultVO(false, "没有任何修改");
    }

    @Override
    public List<String> getTestColList(String category, Integer projectId) {
        if (projectId != null) {
            LambdaQueryWrapper<ProjectTestCol> projectTestColWrapper = new LambdaQueryWrapper<>();
            projectTestColWrapper.eq(ProjectTestCol::getProjectId, projectId);
            List<ProjectTestCol> projectTestCols = projectTestColMapper.selectList(projectTestColWrapper);
            if (projectTestCols != null) {
                List<Integer> cid = projectTestCols.stream()
                        .map(ProjectTestCol::getColId)
                        .distinct()
                        .collect(Collectors.toList());
                LambdaQueryWrapper<TestCategory> testCategoryLambdaQueryWrapper = new LambdaQueryWrapper<>();
                testCategoryLambdaQueryWrapper.eq(TestCategory::getCategory, category);
                TestCategory testCategory = testCategoryMapper.selectOne(testCategoryLambdaQueryWrapper);
                Integer categoryId = testCategory.getId();
                LambdaQueryWrapper<TestCol> testColWrapper = new LambdaQueryWrapper<>();
                testColWrapper.in(TestCol::getId, cid);
                testColWrapper.eq(TestCol::getCategory, category);
                List<TestCol> testCols = testColMapper.selectList(testColWrapper);
                if (testCols != null) {
                    return testCols.stream()
                            .map(TestCol::getTestItem)
                            .distinct()
                            .collect(Collectors.toList());
                }
            }
            return null;
        } else {
            LambdaQueryWrapper<TestCategory> testCategoryLambdaQueryWrapper = new LambdaQueryWrapper<>();
            testCategoryLambdaQueryWrapper.eq(TestCategory::getCategory, category);
            TestCategory testCategory = testCategoryMapper.selectOne(testCategoryLambdaQueryWrapper);
            Integer categoryId = testCategory.getId();
            LambdaQueryWrapper<TestCol> testColWrapper = new LambdaQueryWrapper<>();
            testColWrapper.eq(TestCol::getCategory, category);
            testColWrapper.eq(TestCol::getIsCommon, 1);
            List<TestCol> testCols = testColMapper.selectList(testColWrapper);
            if (testCols != null) {
                return testCols.stream()
                        .map(TestCol::getTestItem)
                        .distinct()
                        .collect(Collectors.toList());
            }
            return null;
        }
    }

    @Override
    public List<String> getTestColChildList(String testItem, Integer projectId) {
        if (projectId != null) {
            LambdaQueryWrapper<TestCol> testColLambdaQueryWrapper = new LambdaQueryWrapper<>();
            testColLambdaQueryWrapper.eq(!testItem.isEmpty(), TestCol::getTestItem, testItem);
            TestCol testCol = testColMapper.selectOne(testColLambdaQueryWrapper);
            LambdaQueryWrapper<ProjectItemChildShow> projectItemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
            projectItemChildShowLambdaQueryWrapper.eq(ProjectItemChildShow::getProjectId, projectId);
            List<ProjectItemChildShow> projectItemChildShows = projectItemChildShowMapper.selectList(projectItemChildShowLambdaQueryWrapper);
            if (projectItemChildShows != null && testCol != null) {
                List<Integer> childIds = projectItemChildShows.stream()
                        .map(ProjectItemChildShow::getItemChildShowId)
                        .distinct()
                        .collect(Collectors.toList());
                LambdaQueryWrapper<ItemChildShow> itemChildShowWrapper = new LambdaQueryWrapper<>();
                itemChildShowWrapper.in(ItemChildShow::getId, childIds);
                itemChildShowWrapper.eq(ItemChildShow::getItemColId, testCol.getId());
                List<ItemChildShow> itemChildShows = itemChildShowMapper.selectList(itemChildShowWrapper);
                if (itemChildShows != null) {
                    return itemChildShows.stream()
                            .map(ItemChildShow::getItemChild)
                            .distinct()
                            .collect(Collectors.toList());
                }
            }
        } else {
            LambdaQueryWrapper<TestCol> testColLambdaQueryWrapper = new LambdaQueryWrapper<>();
            testColLambdaQueryWrapper.eq(!testItem.isEmpty(), TestCol::getTestItem, testItem);
            TestCol testCol = testColMapper.selectOne(testColLambdaQueryWrapper);
            if (testCol != null) {
                Integer colId = testCol.getId();
                LambdaQueryWrapper<ItemChildShow> itemChildShowWrapper = new LambdaQueryWrapper<>();
                itemChildShowWrapper.eq(ItemChildShow::getItemColId, colId);
                itemChildShowWrapper.eq(ItemChildShow::getIsCommon, 1);
                List<ItemChildShow> itemChildShows = itemChildShowMapper.selectList(itemChildShowWrapper);
                if (itemChildShows != null) {
                    return itemChildShows.stream()
                            .map(ItemChildShow::getItemChild)
                            .distinct()
                            .collect(Collectors.toList());
                }
            }
        }
        return null;
    }

    @Override
    public List<String> getTestColChildRuleList(String itemChild, Integer projectId) {
        if (projectId != null) {
            LambdaQueryWrapper<ItemChildShow> itemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
            itemChildShowLambdaQueryWrapper.eq(!itemChild.isEmpty(), ItemChildShow::getItemChild, itemChild);
            ItemChildShow itemChildShow = itemChildShowMapper.selectOne(itemChildShowLambdaQueryWrapper);
            LambdaQueryWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
            projectItemChildRuleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId);
            List<ProjectItemChildRuleShow> projectItemChildRuleShows = projectItemChildRuleShowMapper.selectList(projectItemChildRuleShowLambdaQueryWrapper);
            if (projectItemChildRuleShows != null && itemChildShow != null) {
                List<Integer> ruldIds = projectItemChildRuleShows.stream()
                        .map(ProjectItemChildRuleShow::getItemChildRuleShowId)
                        .distinct()
                        .collect(Collectors.toList());
                LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                itemChildRuleShowLambdaQueryWrapper.in(ItemChildRuleShow::getId, ruldIds);
                itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getItemChildShowId, itemChildShow.getId());
                List<ItemChildRuleShow> itemChildRuleShows = itemChildRuleShowMapper.selectList(itemChildRuleShowLambdaQueryWrapper);
                if (itemChildRuleShows != null) {
                    return itemChildRuleShows.stream()
                            .map(ItemChildRuleShow::getItemChildRule)
                            .distinct()
                            .collect(Collectors.toList());
                }
            }
        } else {
            LambdaQueryWrapper<ItemChildShow> itemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
            itemChildShowLambdaQueryWrapper.eq(!itemChild.isEmpty(), ItemChildShow::getItemChild, itemChild);
            ItemChildShow itemChildShow = itemChildShowMapper.selectOne(itemChildShowLambdaQueryWrapper);
            if (itemChildShow != null) {
                Integer childId = itemChildShow.getId();
                LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getItemChildShowId, childId);
                itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getIsCommon, 1);
                List<ItemChildRuleShow> itemChildRuleShows = itemChildRuleShowMapper.selectList(itemChildRuleShowLambdaQueryWrapper);
                if (itemChildRuleShows != null) {
                    return itemChildRuleShows.stream()
                            .map(ItemChildRuleShow::getItemChildRule)
                            .distinct()
                            .collect(Collectors.toList());
                }
            }
        }
        return null;
    }

    @Override
    public ResultVO insertTest(TestInsertDTO testInsertDTO) {

        // 查询是否存在相同的TestItem
        LambdaQueryWrapper<TestCol> testColLambdaQueryWrapper = new LambdaQueryWrapper<>();
        testColLambdaQueryWrapper.eq(!testInsertDTO.getTestItem().isEmpty(), TestCol::getTestItem, testInsertDTO.getTestItem());
        TestCol testCols = testColMapper.selectOne(testColLambdaQueryWrapper);
        if (testCols != null) {
            LambdaQueryWrapper<ItemChildShow> itemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
            itemChildShowLambdaQueryWrapper.eq(ItemChildShow::getItemColId, testCols.getId());
            itemChildShowLambdaQueryWrapper.eq(ItemChildShow::getItemChild, testInsertDTO.getItemChild());
            ItemChildShow itemChild = itemChildShowMapper.selectOne(itemChildShowLambdaQueryWrapper);
            if (itemChild != null) {
                LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getItemChildShowId, itemChild.getId());
                itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getItemChildRule, testInsertDTO.getItemChildRule());
                ItemChildRuleShow itemChildRule = itemChildRuleShowMapper.selectOne(itemChildRuleShowLambdaQueryWrapper);
                if (itemChildRule != null) {
                    return new ResultVO(false, "测试项、测试子项、测试子项细分项均已存在，如需修改请点击编辑按钮。");
                }
            }
            if (testInsertDTO.getItemChildRule() != null) {
                ItemChildShow itemChildShow = new ItemChildShow();
                itemChildShow.setItemChild(testInsertDTO.getItemChild());
                itemChildShow.setItemColId(testCols.getId());
                // 获取当前最高的 item_child_serial 序号
                String lastItemChildSerial = itemChildShowMapper.getLastItemChildSerial(testCols.getId());
                String newItemChildSerial = generateNextItemChildSerial(lastItemChildSerial, testInsertDTO.getCategory(), testCols.getId());
                // 设置新的 item_child_serial
                itemChildShow.setItemChildSerial(newItemChildSerial);
                if (testInsertDTO.getProjectId() != null) {
                    itemChildShow.setIsCommon(0);
                } else {
                    itemChildShow.setIsCommon(1);
                }
                int insertCount = itemChildShowMapper.insert(itemChildShow);
                if (insertCount <= 0) {
                    return new ResultVO(false, "测试子项插入失败");
                }
                if (testInsertDTO.getProjectId() != null) {
                    ProjectItemChildShow projectItemChildShow = new ProjectItemChildShow();
                    projectItemChildShow.setProjectId(testInsertDTO.getProjectId());
                    projectItemChildShow.setItemChildShowId(itemChildShow.getId());
                    insertCount = projectItemChildShowMapper.insert(projectItemChildShow);
                    if (insertCount <= 0) {
                        return new ResultVO(false, "项目测试子项对应关系插入失败");
                    }
                } else {
                    LambdaQueryWrapper<TestProject> testProjectLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    List<Integer> projectIdList = testProjectMapper.selectList(testProjectLambdaQueryWrapper).stream()
                            .map(TestProject::getId)
                            .distinct()
                            .collect(Collectors.toList());
                    for (Integer projectId : projectIdList) {
                        ProjectItemChildShow newEntry = new ProjectItemChildShow();
                        newEntry.setProjectId(projectId);
                        newEntry.setItemChildShowId(itemChildShow.getId());
                        insertCount = projectItemChildShowMapper.insert(newEntry);
                        if (insertCount <= 0) {
                            return new ResultVO(false, "插入项目子项对应关系失败");
                        }
                    }
                }

                ItemChildRuleShow itemChildRuleShow = new ItemChildRuleShow();
                itemChildRuleShow.setItemChildRule(testInsertDTO.getItemChildRule());
                itemChildRuleShow.setItemChildShowId(itemChildShow.getId());
                // 获取当前最高的 item_child_rule_serial 序号
                String lastItemChildRuleSerial = itemChildRuleShowMapper.getLastItemChildRuleSerial(itemChildShow.getId());
                String itemChildSerialByChilidId = itemChildShowMapper.getItemChildSerialById(itemChildShow.getId());
                String newItemChildRuleSerial = generateNextItemChildRuleSerial(lastItemChildRuleSerial, itemChildSerialByChilidId);
                itemChildRuleShow.setItemChildRuleSerial(newItemChildRuleSerial);
                itemChildRuleShow.setDescription(testInsertDTO.getDescription());
                itemChildRuleShow.setExample(testInsertDTO.getExample());
                if (testInsertDTO.getProjectId() != null) {
                    itemChildRuleShow.setIsCommon(0);
                } else {
                    itemChildRuleShow.setIsCommon(1);
                }
                // 插入itemChildRuleShow
                insertCount = itemChildRuleShowMapper.insert(itemChildRuleShow);
                if (insertCount <= 0) {
                    return new ResultVO(false, "插入细分项失败");
                }
                if (testInsertDTO.getProjectId() != null) {
                    ProjectItemChildRuleShow projectItemChildRuleShow = new ProjectItemChildRuleShow();
                    projectItemChildRuleShow.setProjectId(testInsertDTO.getProjectId());
                    projectItemChildRuleShow.setItemChildRuleShowId(itemChildRuleShow.getId());
                    insertCount = projectItemChildRuleShowMapper.insert(projectItemChildRuleShow);
                    if (insertCount <= 0) {
                        return new ResultVO(false, "插入项目细分项对应关系失败");
                    }
                } else {
                    LambdaQueryWrapper<TestProject> testProjectLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    List<Integer> projectIdList = testProjectMapper.selectList(testProjectLambdaQueryWrapper).stream()
                            .map(TestProject::getId)
                            .distinct()
                            .collect(Collectors.toList());
                    for (Integer projectId : projectIdList) {
                        ProjectItemChildRuleShow newEntry = new ProjectItemChildRuleShow();
                        newEntry.setProjectId(projectId);
                        newEntry.setItemChildRuleShowId(itemChildRuleShow.getId());
                        insertCount = projectItemChildRuleShowMapper.insert(newEntry);
                        if (insertCount <= 0) {
                            return new ResultVO(false, "插入项目细分项对应关系失败");
                        }
                    }
                }

            } else {
                ItemChildShow itemChildShow = new ItemChildShow();
                itemChildShow.setItemChild(testInsertDTO.getItemChild());
                itemChildShow.setItemColId(testCols.getId());
                // 获取当前最高的 item_child_serial 序号
                String lastItemChildSerial = itemChildShowMapper.getLastItemChildSerial(testCols.getId());
                String newItemChildSerial = generateNextItemChildSerial(lastItemChildSerial, testInsertDTO.getCategory(), testCols.getId());
                // 设置新的 item_child_serial
                itemChildShow.setItemChildSerial(newItemChildSerial);
                itemChildShow.setDescription(testInsertDTO.getDescription());
                itemChildShow.setExample(testInsertDTO.getExample());
                if (testInsertDTO.getProjectId() != null) {
                    itemChildShow.setIsCommon(0);
                } else {
                    itemChildShow.setIsCommon(1);
                }
                int insertCount = itemChildShowMapper.insert(itemChildShow);
                if (insertCount <= 0) {
                    return new ResultVO(false, "测试子项插入失败");
                }
                if (testInsertDTO.getProjectId() != null) {
                    ProjectItemChildShow projectItemChildShow = new ProjectItemChildShow();
                    projectItemChildShow.setProjectId(testInsertDTO.getProjectId());
                    projectItemChildShow.setItemChildShowId(itemChildShow.getId());
                    insertCount = projectItemChildShowMapper.insert(projectItemChildShow);
                    if (insertCount <= 0) {
                        return new ResultVO(false, "项目测试子项对应关系插入失败");
                    }
                } else {
                    LambdaQueryWrapper<TestProject> testProjectLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    List<Integer> projectIdList = testProjectMapper.selectList(testProjectLambdaQueryWrapper).stream()
                            .map(TestProject::getId)
                            .distinct()
                            .collect(Collectors.toList());
                    for (Integer projectId : projectIdList) {
                        ProjectItemChildShow newEntry = new ProjectItemChildShow();
                        newEntry.setProjectId(projectId);
                        newEntry.setItemChildShowId(itemChildShow.getId());
                        insertCount = projectItemChildShowMapper.insert(newEntry);
                        if (insertCount <= 0) {
                            return new ResultVO(false, "插入项目子项对应关系失败");
                        }
                    }
                }
            }
        } else {
            if (testInsertDTO.getItemChildRule() != null && !testInsertDTO.getItemChildRule().isEmpty()) {
                TestCol testCol = new TestCol();
                testCol.setTestItem(testInsertDTO.getTestItem());
                testCol.setCategory(testInsertDTO.getCategory());
                // 获取当前最高的序号
                String lastSerialNumber = testColMapper.getLastSerialNumber(testInsertDTO.getCategory());
                String newSerialNumber = generateNextSerialNumber(lastSerialNumber, testInsertDTO.getCategory());
                testCol.setSerialNumber(newSerialNumber);
                if (testInsertDTO.getProjectId() != null) {
                    testCol.setIsCommon(0);
                } else {
                    testCol.setIsCommon(1);
                }
                int insertCount = testColMapper.insert(testCol);
                if (insertCount <= 0) {
                    return new ResultVO(false, "插入测试项失败");
                }
                if (testInsertDTO.getProjectId() != null) {
                    ProjectTestCol projectTestCol = new ProjectTestCol();
                    projectTestCol.setProjectId(testInsertDTO.getProjectId());
                    projectTestCol.setColId(testCol.getId());
                    insertCount = projectTestColMapper.insert(projectTestCol);
                    if (insertCount <= 0) {
                        return new ResultVO(false, "插入项目测试项对应关系失败");
                    }
                } else {
                    LambdaQueryWrapper<TestProject> testProjectLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    List<Integer> projectIdList = testProjectMapper.selectList(testProjectLambdaQueryWrapper).stream()
                            .map(TestProject::getId)
                            .distinct()
                            .collect(Collectors.toList());
                    for (Integer projectId : projectIdList) {
                        ProjectTestCol newEntry = new ProjectTestCol();
                        newEntry.setProjectId(projectId);
                        newEntry.setColId(testCol.getId());
                        insertCount = projectTestColMapper.insert(newEntry);
                        if (insertCount <= 0) {
                            return new ResultVO(false, "插入项目子项对应关系失败");
                        }
                    }
                }
                ItemChildShow itemChildShow = new ItemChildShow();
                itemChildShow.setItemChild(testInsertDTO.getItemChild());
                itemChildShow.setItemColId(testCol.getId());
                // 获取当前最高的 item_child_serial 序号
                String lastItemChildSerial = itemChildShowMapper.getLastItemChildSerial(testCol.getId());
                String newItemChildSerial = generateNextItemChildSerial(lastItemChildSerial, testInsertDTO.getCategory(), testCol.getId());
                // 设置新的 item_child_serial
                itemChildShow.setItemChildSerial(newItemChildSerial);
                if (testInsertDTO.getProjectId() != null) {
                    itemChildShow.setIsCommon(0);
                } else {
                    itemChildShow.setIsCommon(1);
                }
                insertCount = itemChildShowMapper.insert(itemChildShow);
                if (insertCount <= 0) {
                    return new ResultVO(false, "测试子项插入失败");
                }
                if (testInsertDTO.getProjectId() != null) {
                    ProjectItemChildShow projectItemChildShow = new ProjectItemChildShow();
                    projectItemChildShow.setProjectId(testInsertDTO.getProjectId());
                    projectItemChildShow.setItemChildShowId(itemChildShow.getId());
                    insertCount = projectItemChildShowMapper.insert(projectItemChildShow);
                    if (insertCount <= 0) {
                        return new ResultVO(false, "项目测试子项对应关系插入失败");
                    }
                } else {
                    LambdaQueryWrapper<TestProject> testProjectLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    List<Integer> projectIdList = testProjectMapper.selectList(testProjectLambdaQueryWrapper).stream()
                            .map(TestProject::getId)
                            .distinct()
                            .collect(Collectors.toList());
                    for (Integer projectId : projectIdList) {
                        ProjectItemChildShow newEntry = new ProjectItemChildShow();
                        newEntry.setProjectId(projectId);
                        newEntry.setItemChildShowId(itemChildShow.getId());
                        insertCount = projectItemChildShowMapper.insert(newEntry);
                        if (insertCount <= 0) {
                            return new ResultVO(false, "插入项目子项对应关系失败");
                        }
                    }
                }
                ItemChildRuleShow itemChildRuleShow = new ItemChildRuleShow();
                itemChildRuleShow.setItemChildRule(testInsertDTO.getItemChildRule());
                itemChildRuleShow.setItemChildShowId(itemChildShow.getId());
                // 获取当前最高的 item_child_rule_serial 序号
                String lastItemChildRuleSerial = itemChildRuleShowMapper.getLastItemChildRuleSerial(itemChildShow.getId());
                String itemChildSerialByChilidId = itemChildShowMapper.getItemChildSerialById(itemChildShow.getId());
                String newItemChildRuleSerial = generateNextItemChildRuleSerial(lastItemChildRuleSerial, itemChildSerialByChilidId);
                itemChildRuleShow.setItemChildRuleSerial(newItemChildRuleSerial);
                itemChildRuleShow.setDescription(testInsertDTO.getDescription());
                itemChildRuleShow.setExample(testInsertDTO.getExample());
                if (testInsertDTO.getProjectId() != null) {
                    itemChildRuleShow.setIsCommon(0);
                } else {
                    itemChildRuleShow.setIsCommon(1);
                }
                // 插入itemChildRuleShow
                insertCount = itemChildRuleShowMapper.insert(itemChildRuleShow);
                if (insertCount <= 0) {
                    return new ResultVO(false, "插入细分项失败");
                }
                if (testInsertDTO.getProjectId() != null) {
                    ProjectItemChildRuleShow projectItemChildRuleShow = new ProjectItemChildRuleShow();
                    projectItemChildRuleShow.setProjectId(testInsertDTO.getProjectId());
                    projectItemChildRuleShow.setItemChildRuleShowId(itemChildRuleShow.getId());
                    insertCount = projectItemChildRuleShowMapper.insert(projectItemChildRuleShow);
                    if (insertCount <= 0) {
                        return new ResultVO(false, "插入项目细分项对应关系失败");
                    }
                } else {
                    LambdaQueryWrapper<TestProject> testProjectLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    List<Integer> projectIdList = testProjectMapper.selectList(testProjectLambdaQueryWrapper).stream()
                            .map(TestProject::getId)
                            .distinct()
                            .collect(Collectors.toList());
                    for (Integer projectId : projectIdList) {
                        ProjectItemChildRuleShow newEntry = new ProjectItemChildRuleShow();
                        newEntry.setProjectId(projectId);
                        newEntry.setItemChildRuleShowId(itemChildRuleShow.getId());
                        insertCount = projectItemChildRuleShowMapper.insert(newEntry);
                        if (insertCount <= 0) {
                            return new ResultVO(false, "插入项目细分项对应关系失败");
                        }
                    }
                }
            } else if (testInsertDTO.getItemChild() != null && !testInsertDTO.getItemChild().isEmpty()) {
                TestCol testCol = new TestCol();
                testCol.setTestItem(testInsertDTO.getTestItem());
                testCol.setCategory(testInsertDTO.getCategory());
                // 获取当前最高的序号
                String lastSerialNumber = testColMapper.getLastSerialNumber(testInsertDTO.getCategory());
                String newSerialNumber = generateNextSerialNumber(lastSerialNumber, testInsertDTO.getCategory());
                testCol.setSerialNumber(newSerialNumber);
                if (testInsertDTO.getProjectId() != null) {
                    testCol.setIsCommon(0);
                } else {
                    testCol.setIsCommon(1);
                }
                int insertCount = testColMapper.insert(testCol);
                if (insertCount <= 0) {
                    return new ResultVO(false, "插入测试项失败");
                }
                if (testInsertDTO.getProjectId() != null) {
                    ProjectTestCol projectTestCol = new ProjectTestCol();
                    projectTestCol.setProjectId(testInsertDTO.getProjectId());
                    projectTestCol.setColId(testCol.getId());
                    insertCount = projectTestColMapper.insert(projectTestCol);
                    if (insertCount <= 0) {
                        return new ResultVO(false, "插入项目测试项对应关系失败");
                    }
                } else {
                    LambdaQueryWrapper<TestProject> testProjectLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    List<Integer> projectIdList = testProjectMapper.selectList(testProjectLambdaQueryWrapper).stream()
                            .map(TestProject::getId)
                            .distinct()
                            .collect(Collectors.toList());
                    for (Integer projectId : projectIdList) {
                        ProjectTestCol newEntry = new ProjectTestCol();
                        newEntry.setProjectId(projectId);
                        newEntry.setColId(testCol.getId());
                        insertCount = projectTestColMapper.insert(newEntry);
                        if (insertCount <= 0) {
                            return new ResultVO(false, "插入项目子项对应关系失败");
                        }
                    }
                }
                ItemChildShow itemChildShow = new ItemChildShow();
                itemChildShow.setItemChild(testInsertDTO.getItemChild());
                itemChildShow.setItemColId(testCol.getId());
                // 获取当前最高的 item_child_serial 序号
                String lastItemChildSerial = itemChildShowMapper.getLastItemChildSerial(testCol.getId());
                String newItemChildSerial = generateNextItemChildSerial(lastItemChildSerial, testInsertDTO.getCategory(), testCol.getId());
                // 设置新的 item_child_serial
                itemChildShow.setItemChildSerial(newItemChildSerial);
                itemChildShow.setDescription(testInsertDTO.getDescription());
                itemChildShow.setExample(testInsertDTO.getExample());
                if (testInsertDTO.getProjectId() != null) {
                    itemChildShow.setIsCommon(0);
                } else {
                    itemChildShow.setIsCommon(1);
                }
                insertCount = itemChildShowMapper.insert(itemChildShow);
                if (insertCount <= 0) {
                    return new ResultVO(false, "测试子项插入失败");
                }
                if (testInsertDTO.getProjectId() != null) {
                    ProjectItemChildShow projectItemChildShow = new ProjectItemChildShow();
                    projectItemChildShow.setProjectId(testInsertDTO.getProjectId());
                    projectItemChildShow.setItemChildShowId(itemChildShow.getId());
                    insertCount = projectItemChildShowMapper.insert(projectItemChildShow);
                    if (insertCount <= 0) {
                        return new ResultVO(false, "项目测试子项对应关系插入失败");
                    }
                } else {
                    LambdaQueryWrapper<TestProject> testProjectLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    List<Integer> projectIdList = testProjectMapper.selectList(testProjectLambdaQueryWrapper).stream()
                            .map(TestProject::getId)
                            .distinct()
                            .collect(Collectors.toList());
                    for (Integer projectId : projectIdList) {
                        ProjectItemChildShow newEntry = new ProjectItemChildShow();
                        newEntry.setProjectId(projectId);
                        newEntry.setItemChildShowId(itemChildShow.getId());
                        insertCount = projectItemChildShowMapper.insert(newEntry);
                        if (insertCount <= 0) {
                            return new ResultVO(false, "插入项目子项对应关系失败");
                        }
                    }
                }
            } else {
                TestCol testCol = new TestCol();
                testCol.setTestItem(testInsertDTO.getTestItem());
                testCol.setDescription(testInsertDTO.getDescription());
                testCol.setExample(testInsertDTO.getExample());
                testCol.setCategory(testInsertDTO.getCategory());
                // 获取当前最高的序号
                String lastSerialNumber = testColMapper.getLastSerialNumber(testInsertDTO.getCategory());
                String newSerialNumber = generateNextSerialNumber(lastSerialNumber, testInsertDTO.getCategory());
                testCol.setSerialNumber(newSerialNumber);
                if (testInsertDTO.getProjectId() != null) {
                    testCol.setIsCommon(0);
                } else {
                    testCol.setIsCommon(1);
                }
                int insertCount = testColMapper.insert(testCol);
                if (insertCount <= 0) {
                    return new ResultVO(false, "插入测试项失败");
                }
                if (testInsertDTO.getProjectId() != null) {
                    ProjectTestCol projectTestCol = new ProjectTestCol();
                    projectTestCol.setProjectId(testInsertDTO.getProjectId());
                    projectTestCol.setColId(testCol.getId());
                    insertCount = projectTestColMapper.insert(projectTestCol);
                    if (insertCount <= 0) {
                        return new ResultVO(false, "插入项目测试项对应关系失败");
                    }
                } else {
                    LambdaQueryWrapper<TestProject> testProjectLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    List<Integer> projectIdList = testProjectMapper.selectList(testProjectLambdaQueryWrapper).stream()
                            .map(TestProject::getId)
                            .distinct()
                            .collect(Collectors.toList());
                    for (Integer projectId : projectIdList) {
                        ProjectTestCol newEntry = new ProjectTestCol();
                        newEntry.setProjectId(projectId);
                        newEntry.setColId(testCol.getId());
                        insertCount = projectTestColMapper.insert(newEntry);
                        if (insertCount <= 0) {
                            return new ResultVO(false, "插入项目子项对应关系失败");
                        }
                    }
                }
            }
        }
        //延时双删
        taskBean.setProjectId(testInsertDTO.getProjectId());
        Thread thread = new Thread(taskBean);
        thread.start();
        return new ResultVO(true, "测试项、子项、细分项已插入");
    }

    @Override
    public boolean deleteTest(Integer colId, Integer childId, Integer ruleId, Integer projectId) {
        boolean isSuccessful = true;
        if (projectId == null) {
            if (colId != null) {
                LambdaQueryWrapper<TestCol> testColLambdaQueryWrapper = new LambdaQueryWrapper<>();
                testColLambdaQueryWrapper.eq(TestCol::getId, colId);
                int deleteCount = testColMapper.delete(testColLambdaQueryWrapper);
                if (deleteCount <= 0) {
                    isSuccessful = false;
                }
                LambdaQueryWrapper<ItemChildShow> ItemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                ItemChildShowLambdaQueryWrapper.eq(ItemChildShow::getItemColId, colId);
                List<ItemChildShow> itemChildShows = itemChildShowMapper.selectList(ItemChildShowLambdaQueryWrapper);
                if (!itemChildShows.isEmpty()) {
                    List<Integer> childIds = itemChildShows.stream()
                            .map(ItemChildShow::getId)
                            .collect(Collectors.toList());
                    LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    itemChildRuleShowLambdaQueryWrapper.in(ItemChildRuleShow::getItemChildShowId, childIds);
                    deleteCount = itemChildRuleShowMapper.delete(itemChildRuleShowLambdaQueryWrapper);
                    if (deleteCount <= 0) {
                        isSuccessful = false;
                    }
                    deleteCount = itemChildShowMapper.delete(ItemChildShowLambdaQueryWrapper);
                    if (deleteCount <= 0) {
                        isSuccessful = false;
                    }
                }

            }
            if (childId != null) {
                LambdaQueryWrapper<ItemChildShow> ItemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                ItemChildShowLambdaQueryWrapper.eq(ItemChildShow::getId, childId);
                int deleteCount = itemChildShowMapper.delete(ItemChildShowLambdaQueryWrapper);
                if (deleteCount <= 0) {
                    isSuccessful = false;
                }
                LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getItemChildShowId, childId);
                deleteCount = itemChildRuleShowMapper.delete(itemChildRuleShowLambdaQueryWrapper);
                if (deleteCount <= 0) {
                    isSuccessful = false;
                }
            }
            if (ruleId != null) {
                LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getId, ruleId);
                int deleteCount = itemChildRuleShowMapper.delete(itemChildRuleShowLambdaQueryWrapper);
                if (deleteCount <= 0) {
                    isSuccessful = false;
                }
            }
        } else {
            if (colId != null) {
                LambdaQueryWrapper<TestCol> testColLambdaQueryWrapper = new LambdaQueryWrapper<>();
                testColLambdaQueryWrapper.eq(TestCol::getId, colId);
                int deleteCount = testColMapper.delete(testColLambdaQueryWrapper);
                if (deleteCount <= 0) {
                    isSuccessful = false;
                }
                LambdaQueryWrapper<ProjectTestCol> projectTestColLambdaQueryWrapper = new LambdaQueryWrapper<>();
                projectTestColLambdaQueryWrapper.eq(ProjectTestCol::getProjectId, projectId);
                projectTestColLambdaQueryWrapper.eq(ProjectTestCol::getColId, colId);
                deleteCount = projectTestColMapper.delete(projectTestColLambdaQueryWrapper);
                if (deleteCount <= 0) {
                    isSuccessful = false;
                }
                LambdaQueryWrapper<ItemChildShow> ItemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                ItemChildShowLambdaQueryWrapper.eq(ItemChildShow::getItemColId, colId);
                List<ItemChildShow> itemChildShows = itemChildShowMapper.selectList(ItemChildShowLambdaQueryWrapper);
                if (!itemChildShows.isEmpty()) {
                    List<Integer> childIds = itemChildShows.stream()
                            .map(ItemChildShow::getId)
                            .collect(Collectors.toList());
                    LambdaQueryWrapper<ProjectItemChildShow> projectItemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    projectItemChildShowLambdaQueryWrapper.eq(ProjectItemChildShow::getProjectId, projectId);
                    projectItemChildShowLambdaQueryWrapper.in(ProjectItemChildShow::getItemChildShowId, childIds);
                    deleteCount = projectItemChildShowMapper.delete(projectItemChildShowLambdaQueryWrapper);
                    if (deleteCount <= 0) {
                        isSuccessful = false;
                    }
                    LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    itemChildRuleShowLambdaQueryWrapper.in(ItemChildRuleShow::getItemChildShowId, childIds);
                    List<ItemChildRuleShow> itemChildRuleShows = itemChildRuleShowMapper.selectList(itemChildRuleShowLambdaQueryWrapper);
                    if (!itemChildRuleShows.isEmpty()) {
                        List<Integer> ruldIds = itemChildRuleShows.stream()
                                .map(ItemChildRuleShow::getId)
                                .collect(Collectors.toList());
                        LambdaQueryWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                        projectItemChildRuleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId);
                        projectItemChildRuleShowLambdaQueryWrapper.in(ProjectItemChildRuleShow::getItemChildRuleShowId, ruldIds);
                        deleteCount = projectItemChildRuleShowMapper.delete(projectItemChildRuleShowLambdaQueryWrapper);
                        if (deleteCount <= 0) {
                            isSuccessful = false;
                        }
                        deleteCount = itemChildRuleShowMapper.delete(itemChildRuleShowLambdaQueryWrapper);
                        if (deleteCount <= 0) {
                            isSuccessful = false;
                        }
                    }
                    deleteCount = itemChildShowMapper.delete(ItemChildShowLambdaQueryWrapper);
                    if (deleteCount <= 0) {
                        isSuccessful = false;
                    }
                }
            }
            if (childId != null) {
                LambdaQueryWrapper<ItemChildShow> ItemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                ItemChildShowLambdaQueryWrapper.eq(ItemChildShow::getId, childId);
                int deleteCount = itemChildShowMapper.delete(ItemChildShowLambdaQueryWrapper);
                if (deleteCount <= 0) {
                    isSuccessful = false;
                }
                LambdaQueryWrapper<ProjectItemChildShow> projectItemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                projectItemChildShowLambdaQueryWrapper.eq(ProjectItemChildShow::getProjectId, projectId);
                projectItemChildShowLambdaQueryWrapper.eq(ProjectItemChildShow::getItemChildShowId, childId);
                deleteCount = projectItemChildShowMapper.delete(projectItemChildShowLambdaQueryWrapper);
                if (deleteCount <= 0) {
                    isSuccessful = false;
                }
                LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getItemChildShowId, childId);
                List<ItemChildRuleShow> itemChildRuleShows = itemChildRuleShowMapper.selectList(itemChildRuleShowLambdaQueryWrapper);
                if (!itemChildRuleShows.isEmpty()) {
                    List<Integer> ruldIds = itemChildRuleShows.stream()
                            .map(ItemChildRuleShow::getId)
                            .collect(Collectors.toList());
                    LambdaQueryWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    projectItemChildRuleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId);
                    projectItemChildRuleShowLambdaQueryWrapper.in(ProjectItemChildRuleShow::getItemChildRuleShowId, ruldIds);
                    deleteCount = projectItemChildRuleShowMapper.delete(projectItemChildRuleShowLambdaQueryWrapper);
                    if (deleteCount <= 0) {
                        isSuccessful = false;
                    }
                    deleteCount = itemChildRuleShowMapper.delete(itemChildRuleShowLambdaQueryWrapper);
                    if (deleteCount <= 0) {
                        isSuccessful = false;
                    }
                }
            }
            if (ruleId != null) {
                LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getId, ruleId);
                int deleteCount = itemChildRuleShowMapper.delete(itemChildRuleShowLambdaQueryWrapper);
                if (deleteCount <= 0) {
                    isSuccessful = false;
                }
                LambdaQueryWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                projectItemChildRuleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId);
                projectItemChildRuleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getItemChildRuleShowId, ruleId);
                deleteCount = projectItemChildRuleShowMapper.delete(projectItemChildRuleShowLambdaQueryWrapper);
                if (deleteCount <= 0) {
                    isSuccessful = false;
                }
            }
        }
        return isSuccessful;
    }

    @Override
    public boolean setIsPass(IsPassDTO isPassDTO) {
        Integer colId = isPassDTO.getColId();
        Integer childId = isPassDTO.getChildId();
        Integer ruleId = isPassDTO.getRuleId();
        Integer projectId = isPassDTO.getProjectId();
        Integer flag = isPassDTO.getFlag();
        String errorInfo = isPassDTO.getErrorInfo();
        if (projectId != null) {
            int isPass = flag;
            if (colId != null) {
                LambdaUpdateWrapper<ProjectTestCol> projectTestColLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                projectTestColLambdaUpdateWrapper.eq(ProjectTestCol::getProjectId, projectId);
                projectTestColLambdaUpdateWrapper.eq(ProjectTestCol::getColId, colId);
                projectTestColLambdaUpdateWrapper.set(ProjectTestCol::getIsPassed, isPass).set(ProjectTestCol::getErrorInfo, errorInfo);
                int colUpdateItem = projectTestColMapper.update(projectTestColLambdaUpdateWrapper);
                //更新子项
                LambdaQueryWrapper<ItemChildShow> itemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                itemChildShowLambdaQueryWrapper.eq(ItemChildShow::getItemColId, colId).select(ItemChildShow::getId);
                List<Integer> itemChildShowIdsUsedSelect = itemChildShowMapper.selectList(itemChildShowLambdaQueryWrapper).stream().map(ItemChildShow::getId).collect(Collectors.toList());
                if (!itemChildShowIdsUsedSelect.isEmpty()) {
                    LambdaQueryWrapper<ProjectItemChildShow> projectItemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    projectItemChildShowLambdaQueryWrapper.eq(ProjectItemChildShow::getProjectId, projectId).in(ProjectItemChildShow::getItemChildShowId, itemChildShowIdsUsedSelect);
                    List<Integer> itemChildShowIds = projectItemChildShowMapper.selectList(projectItemChildShowLambdaQueryWrapper).stream().map(ProjectItemChildShow::getItemChildShowId).collect(Collectors.toList());
                    LambdaUpdateWrapper<ProjectItemChildShow> projectItemChildShowLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                    projectItemChildShowLambdaUpdateWrapper.eq(ProjectItemChildShow::getProjectId, projectId);
                    projectItemChildShowLambdaUpdateWrapper.in(ProjectItemChildShow::getItemChildShowId, itemChildShowIds);
                    projectItemChildShowLambdaUpdateWrapper.set(ProjectItemChildShow::getIsPassed, isPass).set(ProjectItemChildShow::getErrorInfo, errorInfo);
                    int childUpdateItem = projectItemChildShowMapper.update(projectItemChildShowLambdaUpdateWrapper);
                    //更新子项细则
                    LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    itemChildRuleShowLambdaQueryWrapper.in(ItemChildRuleShow::getItemChildShowId, itemChildShowIds).select(ItemChildRuleShow::getId);
                    List<Integer> itemChildRuleShowIdsUsedSelect = itemChildRuleShowMapper.selectList(itemChildRuleShowLambdaQueryWrapper).stream().map(ItemChildRuleShow::getId).collect(Collectors.toList());
                    if (!itemChildRuleShowIdsUsedSelect.isEmpty()) {
                        LambdaQueryWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                        projectItemChildRuleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId).in(ProjectItemChildRuleShow::getItemChildRuleShowId, itemChildRuleShowIdsUsedSelect).select(ProjectItemChildRuleShow::getItemChildRuleShowId);
                        List<Integer> itemChildRuleShowIds = projectItemChildRuleShowMapper.selectList(projectItemChildRuleShowLambdaQueryWrapper).stream().map(ProjectItemChildRuleShow::getItemChildRuleShowId).collect(Collectors.toList());
                        LambdaUpdateWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                        projectItemChildRuleShowLambdaUpdateWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId);
                        projectItemChildRuleShowLambdaUpdateWrapper.in(ProjectItemChildRuleShow::getItemChildRuleShowId, itemChildRuleShowIds);
                        projectItemChildRuleShowLambdaUpdateWrapper.set(ProjectItemChildRuleShow::getIsPassed, isPass).set(ProjectItemChildRuleShow::getErrorInfo, errorInfo);
                        return projectItemChildRuleShowMapper.update(projectItemChildRuleShowLambdaUpdateWrapper) > 0;
                    }
                    return childUpdateItem > 0;
                }
                return colUpdateItem > 0;

            } else if (childId != null) {
                LambdaUpdateWrapper<ProjectItemChildShow> projectItemChildShowLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                projectItemChildShowLambdaUpdateWrapper.eq(ProjectItemChildShow::getProjectId, projectId);
                projectItemChildShowLambdaUpdateWrapper.eq(ProjectItemChildShow::getItemChildShowId, childId);
                projectItemChildShowLambdaUpdateWrapper.set(ProjectItemChildShow::getIsPassed, isPass).set(ProjectItemChildShow::getErrorInfo, errorInfo);
                int updateItem = projectItemChildShowMapper.update(projectItemChildShowLambdaUpdateWrapper);
                //更新子项细则
                LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getItemChildShowId, childId).select(ItemChildRuleShow::getId);
                List<Integer> itemChildRuleShowIdsUsedSelect = itemChildRuleShowMapper.selectList(itemChildRuleShowLambdaQueryWrapper).stream().map(ItemChildRuleShow::getId).collect(Collectors.toList());
                if (!itemChildRuleShowIdsUsedSelect.isEmpty()) {
                    LambdaQueryWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    projectItemChildRuleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId).in(ProjectItemChildRuleShow::getItemChildRuleShowId, itemChildRuleShowIdsUsedSelect).select(ProjectItemChildRuleShow::getItemChildRuleShowId);
                    List<Integer> itemChildRuleShowIds = projectItemChildRuleShowMapper.selectList(projectItemChildRuleShowLambdaQueryWrapper).stream().map(ProjectItemChildRuleShow::getItemChildRuleShowId).collect(Collectors.toList());
                    LambdaUpdateWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                    projectItemChildRuleShowLambdaUpdateWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId);
                    projectItemChildRuleShowLambdaUpdateWrapper.in(ProjectItemChildRuleShow::getItemChildRuleShowId, itemChildRuleShowIds);
                    projectItemChildRuleShowLambdaUpdateWrapper.set(ProjectItemChildRuleShow::getIsPassed, isPass).set(ProjectItemChildRuleShow::getErrorInfo, errorInfo);
                    projectItemChildRuleShowMapper.update(projectItemChildRuleShowLambdaUpdateWrapper);
                }
                updateTestColByChildItem(childId, projectId, isPass);
                return updateItem > 0;
            } else {
                LambdaUpdateWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                projectItemChildRuleShowLambdaUpdateWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId);
                projectItemChildRuleShowLambdaUpdateWrapper.eq(ProjectItemChildRuleShow::getItemChildRuleShowId, ruleId);
                projectItemChildRuleShowLambdaUpdateWrapper.set(ProjectItemChildRuleShow::getIsPassed, isPass).set(ProjectItemChildRuleShow::getErrorInfo, errorInfo);
                projectItemChildRuleShowMapper.update(projectItemChildRuleShowLambdaUpdateWrapper);
                updateChildByChildRule(ruleId, projectId, isPass);
                Integer doUpdateChildId = updateChildByChildRule(ruleId, projectId, isPass);
                updateTestColByChildItem(doUpdateChildId, projectId, isPass);
                return true;
            }

        }
        return false;
    }

    private Integer updateChildByChildRule(Integer ruleId, Integer projectId, int isPass) {
        ItemChildShow itemChildShow = getChildShowFromRule(ruleId);
        LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
        itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getItemChildShowId, itemChildShow.getId());
        List<ItemChildRuleShow> itemChildRuleShowList = itemChildRuleShowMapper.selectList(itemChildRuleShowLambdaQueryWrapper);
        List<Integer> ruleIds = itemChildRuleShowList.stream().map(ItemChildRuleShow::getId).collect(Collectors.toList());
        LambdaQueryWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
        projectItemChildRuleShowLambdaQueryWrapper.in(ProjectItemChildRuleShow::getItemChildRuleShowId, ruleIds).eq(ProjectItemChildRuleShow::getProjectId, projectId);
        Integer allRuleNum = projectItemChildRuleShowMapper.selectList(projectItemChildRuleShowLambdaQueryWrapper).size();
        projectItemChildRuleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getIsPassed, isPass);
        Integer selectedCount = projectItemChildRuleShowMapper.selectList(projectItemChildRuleShowLambdaQueryWrapper).size();
        LambdaQueryWrapper<ProjectItemChildRuleShow> ruleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
        ruleShowLambdaQueryWrapper.in(ProjectItemChildRuleShow::getItemChildRuleShowId, ruleIds).eq(ProjectItemChildRuleShow::getProjectId, projectId);
        ruleShowLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getIsPassed, 0);
        List<Integer> projectItemChildRuleShowsIds = projectItemChildRuleShowMapper.selectList(ruleShowLambdaQueryWrapper).stream().map(ProjectItemChildRuleShow::getItemChildRuleShowId).collect(Collectors.toList());
        List<ItemChildRuleShow> notPassdRule = new ArrayList<>();
        if (!projectItemChildRuleShowsIds.isEmpty()) {
            notPassdRule = itemChildRuleShowMapper.selectBatchIds(projectItemChildRuleShowsIds);
        }
        LambdaUpdateWrapper<ProjectItemChildShow> childShowLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        if (!allRuleNum.equals(selectedCount)) {
            childShowLambdaUpdateWrapper.set(ProjectItemChildShow::getIsPassed, 0);
            String str = "当前未通过项：";
            for (ItemChildRuleShow itemChildRuleShow : notPassdRule) {
                str += " " + itemChildRuleShow.getItemChildRule();
            }
            childShowLambdaUpdateWrapper.set(ProjectItemChildShow::getErrorInfo, str);
        } else {
            if (isPass == 0) {
                childShowLambdaUpdateWrapper.set(ProjectItemChildShow::getIsPassed, 0);
                String str = "当前未通过项：";
                for (ItemChildRuleShow itemChildRuleShow : notPassdRule) {
                    str += " " + itemChildRuleShow.getItemChildRule();
                }
                childShowLambdaUpdateWrapper.set(ProjectItemChildShow::getErrorInfo, str);
            } else {
                childShowLambdaUpdateWrapper.set(ProjectItemChildShow::getIsPassed, 1);
                childShowLambdaUpdateWrapper.set(ProjectItemChildShow::getErrorInfo, null);
            }
        }
        childShowLambdaUpdateWrapper.eq(ProjectItemChildShow::getProjectId, projectId);
        childShowLambdaUpdateWrapper.eq(ProjectItemChildShow::getItemChildShowId, itemChildShow.getId());
        projectItemChildShowMapper.update(childShowLambdaUpdateWrapper);
        return itemChildShow.getId();
    }

    private ItemChildShow getChildShowFromRule(Integer ruleId) {
        LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
        itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getId, ruleId);
        ItemChildRuleShow itemChildRuleShow = itemChildRuleShowMapper.selectOne(itemChildRuleShowLambdaQueryWrapper);
        LambdaQueryWrapper<ItemChildShow> itemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
        itemChildShowLambdaQueryWrapper.eq(ItemChildShow::getId, itemChildRuleShow.getItemChildShowId());
        return itemChildShowMapper.selectOne(itemChildShowLambdaQueryWrapper);
    }

    private void updateTestColByChildItem(Integer childId, Integer projectId, int isPass) {
        TestCol testCol = getTestColFromChildId(childId);
        LambdaQueryWrapper<ItemChildShow> itemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
        itemChildShowLambdaQueryWrapper.eq(ItemChildShow::getItemColId, testCol.getId());
        List<ItemChildShow> itemChildShows = itemChildShowMapper.selectList(itemChildShowLambdaQueryWrapper);
        List<Integer> childIds = itemChildShows.stream().map(ItemChildShow::getId).collect(Collectors.toList());
        LambdaQueryWrapper<ProjectItemChildShow> projectItemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
        projectItemChildShowLambdaQueryWrapper.in(ProjectItemChildShow::getItemChildShowId, childIds).eq(ProjectItemChildShow::getProjectId, projectId);
        Integer allChildNum = projectItemChildShowMapper.selectList(projectItemChildShowLambdaQueryWrapper).size();
        projectItemChildShowLambdaQueryWrapper.eq(ProjectItemChildShow::getIsPassed, isPass);
        Integer selectedCount = projectItemChildShowMapper.selectList(projectItemChildShowLambdaQueryWrapper).size();
        LambdaQueryWrapper<ProjectItemChildShow> childShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
        childShowLambdaQueryWrapper.in(ProjectItemChildShow::getItemChildShowId, childIds).eq(ProjectItemChildShow::getProjectId, projectId);
        childShowLambdaQueryWrapper.eq(ProjectItemChildShow::getIsPassed, 0);
        List<Integer> notPassdChildIds = projectItemChildShowMapper.selectList(childShowLambdaQueryWrapper).stream().map(ProjectItemChildShow::getItemChildShowId).collect(Collectors.toList());
        List<ItemChildShow> itemChildShowList = new ArrayList<>();
        if (!notPassdChildIds.isEmpty()) {
            itemChildShowList = itemChildShowMapper.selectBatchIds(notPassdChildIds);
        }
        LambdaUpdateWrapper<ProjectTestCol> projectTestColLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        if (!Objects.equals(allChildNum, selectedCount)) {
            String str = "当前未通过项：";
            for (ItemChildShow itemChildShow : itemChildShowList) {
                str += " " + itemChildShow.getItemChild();
            }
            projectTestColLambdaUpdateWrapper.set(ProjectTestCol::getIsPassed, 0);
            projectTestColLambdaUpdateWrapper.set(ProjectTestCol::getErrorInfo, str);
        } else {
            if (isPass == 0) {
                String str = "当前未通过项：";
                for (ItemChildShow itemChildShow : itemChildShowList) {
                    str += " " + itemChildShow.getItemChild();
                }
                projectTestColLambdaUpdateWrapper.set(ProjectTestCol::getIsPassed, 0);
                projectTestColLambdaUpdateWrapper.set(ProjectTestCol::getErrorInfo, str);
            } else {
                projectTestColLambdaUpdateWrapper.set(ProjectTestCol::getIsPassed, 1);
                projectTestColLambdaUpdateWrapper.set(ProjectTestCol::getErrorInfo, null);
            }

        }
        projectTestColLambdaUpdateWrapper.eq(ProjectTestCol::getColId, testCol.getId());
        projectTestColLambdaUpdateWrapper.eq(ProjectTestCol::getProjectId, projectId);
        projectTestColMapper.update(projectTestColLambdaUpdateWrapper);
    }

    private TestCol getTestColFromChildId(Integer childId) {
        LambdaQueryWrapper<ItemChildShow> itemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
        itemChildShowLambdaQueryWrapper.eq(ItemChildShow::getId, childId);
        ItemChildShow itemChildShow = itemChildShowMapper.selectOne(itemChildShowLambdaQueryWrapper);
        LambdaQueryWrapper<TestCol> testColLambdaQueryWrapper = new LambdaQueryWrapper<>();
        testColLambdaQueryWrapper.eq(TestCol::getId, itemChildShow.getItemColId());
        return testColMapper.selectOne(testColLambdaQueryWrapper);
    }

    @Override
    public List<ColDto> getTestShowTable(Integer projectId) throws InterruptedException, ExecutionException {
        ExecutorService executor = Executors.newFixedThreadPool(4);
        List<TestCategory> testCategories = testCategoryMapper.selectList(new LambdaQueryWrapper<>());
        CountDownLatch countDownLatch = new CountDownLatch(testCategories.size());
        List<Future<List<ColDto>>> futures = new ArrayList<>();
        List<List<ColDto>> colDtoList = Collections.synchronizedList(new ArrayList<>());
        List<ColDto> colDtos = new ArrayList<>();
        for (TestCategory testCategory : testCategories) {
            String category = testCategory.getCategory();
            ReadColDtoThread readColDtoThread = new ReadColDtoThread();
            readColDtoThread.setCategory(category);
            readColDtoThread.setProjectId(projectId);
            readColDtoThread.setProjectTestColMapper(projectTestColMapper);
            readColDtoThread.setTestColMapper(testColMapper);
            readColDtoThread.setItemChildShowMapper(itemChildShowMapper);
            readColDtoThread.setProjectItemChildShowMapper(projectItemChildShowMapper);
            readColDtoThread.setProjectItemChildRuleShowMapper(projectItemChildRuleShowMapper);
            readColDtoThread.setItemChildRuleShowMapper(itemChildRuleShowMapper);
            readColDtoThread.setTotalColDtoList(colDtoList);
            readColDtoThread.setCountDownLatch(countDownLatch);
            futures.add(executor.submit(readColDtoThread));
        }
        countDownLatch.await();
        for (Future<List<ColDto>> future : futures) {
            colDtos.addAll(future.get());
        }
        return colDtos;
    }

    @Override
    public List<ColDto> getTestShowTableWithCategory(Integer projectId, String testColName) {
        List<TestColVO> testColVOList = new ArrayList<>();
        List<TestCol> testColList = new ArrayList<>();
        LambdaQueryWrapper<TestCol> queryWrapper = new LambdaQueryWrapper<>();
        if (projectId != null) {
            LambdaQueryWrapper<TestProject> testVOLambdaQueryWrapper = new LambdaQueryWrapper<>();
            testVOLambdaQueryWrapper.eq(TestProject::getId, projectId);
            TestProject testProject = testProjectMapper.selectOne(testVOLambdaQueryWrapper);
            Map<Integer, Integer> colsMap = new HashMap<>();
            Map<Integer, String> colErrorMap = new HashMap<>();
            if (testProject != null) {
                LambdaQueryWrapper<ProjectTestCol> projectTestColQueryWrapper = new LambdaQueryWrapper<>();
                projectTestColQueryWrapper.eq(ProjectTestCol::getProjectId, projectId);
                List<ProjectTestCol> projectTestColList = projectTestColMapper.selectList(projectTestColQueryWrapper);
                for (ProjectTestCol projectTestCol : projectTestColList) {
                    colsMap.put(projectTestCol.getColId(), projectTestCol.getIsPassed());
                    colErrorMap.put(projectTestCol.getColId(), projectTestCol.getErrorInfo());
                }
                List<Integer> colIds = projectTestColList.stream()
                        .map(ProjectTestCol::getColId)
                        .distinct()
                        .collect(Collectors.toList());
                queryWrapper.in(!colIds.isEmpty(), TestCol::getId, colIds);
                if (testColName.contains("BL") || testColName.contains("CL")) {
                    queryWrapper.eq(TestCol::getCategory, "PLCopen合规性测试软件");
                } else {
                    queryWrapper.eq(TestCol::getCategory, testColName);
                }
            }
            testColList = testColMapper.selectList(queryWrapper);
            if (testColName.contains("BL")) {
                testColList = testColList.stream().filter(testCol -> testCol.getTestItem().contains("BL")).collect(Collectors.toList());
            }
            if (testColName.contains("CL")) {
                testColList = testColList.stream().filter(testCol -> testCol.getTestItem().contains("CL")).collect(Collectors.toList());
            }
            for (TestCol testCol : testColList) {
                TestColVO testColVO = new TestColVO();
                testColVO.setId(testCol.getId());
                testColVO.setNumber(testCol.getSerialNumber());
                testColVO.setTestItem(testCol.getTestItem());
                testColVO.setDescription(testCol.getDescription());
                testColVO.setExample(testCol.getExample());
                testColVO.setCategory(testCol.getCategory());
                Integer flag = colsMap.get(testCol.getId());
                testColVO.setFlag(flag);
                testColVO.setErrorInfo(colErrorMap.get(testCol.getId()));
                List<ItemChildVO> itemChildVOList = getItemChildVOList(projectId, testCol.getId(), testColName);
                itemChildVOList.sort(((o1, o2) -> {
                    String[] o1Index = o1.getNumber().split("-");
                    String[] o2Index = o2.getNumber().split("-");
                    Integer o1Num = Integer.parseInt(o1Index[o1Index.length - 1]);
                    Integer o2Num = Integer.parseInt(o2Index[o1Index.length - 1]);
                    return o1Num - o2Num;
                }));
                testColVO.setChildren(itemChildVOList);
                testColVOList.add(testColVO);
            }
        }
        testColVOList.sort((o1, o2) -> {
            String[] o1Index = o1.getNumber().split("-");
            String[] o2Index = o2.getNumber().split("-");
            Integer o1Num = Integer.parseInt(o1Index[o1Index.length - 1]);
            Integer o2Num = Integer.parseInt(o2Index[o1Index.length - 1]);
            return o1Num - o2Num;
        });
        List<ColDto> colDtos = new ArrayList<>();
        testColVOList.sort(new Comparator<TestColVO>() {
            private final Pattern pattern = Pattern.compile("t(\\d+)-(\\d+)");

            @Override
            public int compare(TestColVO o1, TestColVO o2) {
                Matcher m1 = pattern.matcher(o1.getNumber());
                Matcher m2 = pattern.matcher(o2.getNumber());

                if (m1.find() && m2.find()) {
                    int mainNum1 = Integer.parseInt(m1.group(1));
                    int subNum1 = Integer.parseInt(m1.group(2));
                    int mainNum2 = Integer.parseInt(m2.group(1));
                    int subNum2 = Integer.parseInt(m2.group(2));
                    if (mainNum1 != mainNum2) {
                        return Integer.compare(mainNum1, mainNum2);
                    } else {
                        return Integer.compare(subNum1, subNum2);
                    }
                }
                return 0;
            }
        });

        for (TestColVO testColVO : testColVOList) {
            List<ItemChildVO> children = testColVO.getChildren();
            if (children.isEmpty()) {
                ColDto colDto = new ColDto();
                colDto.setTestItem(testColVO.getTestItem());
                colDto.setSerialNumber(testColVO.getNumber());
                colDto.setItemChild(null);
                colDto.setItemChildRule(null);
                colDto.setTestResult(testColVO.getFlag() != 1 ? "不通过" : "已通过");
                colDto.setErrorInfo(testColVO.getErrorInfo());
                colDtos.add(colDto);
            } else {
                for (ItemChildVO child : children) {
                    if (child.getChildren().isEmpty()) {
                        ColDto colDto = new ColDto();
                        colDto.setTestItem(testColVO.getTestItem());
                        colDto.setSerialNumber(child.getNumber());
                        colDto.setItemChild(child.getItemChild());
                        colDto.setItemChildRule(null);
                        colDto.setTestResult(child.getFlag() != 1 ? "不通过" : "已通过");
                        colDto.setErrorInfo(child.getErrorInfo());
                        colDtos.add(colDto);
                    } else {
                        for (ItemChildRuleVO childChild : child.getChildren()) {
                            ColDto colDto = new ColDto();
                            colDto.setTestItem(testColVO.getTestItem());
                            colDto.setSerialNumber(childChild.getNumber());
                            colDto.setItemChild(child.getItemChild());
                            colDto.setItemChildRule(childChild.getItemChildRule());
                            colDto.setTestResult(childChild.getFlag() != 1 ? "不通过" : "已通过");
                            colDto.setErrorInfo(childChild.getErrorInfo());
                            colDtos.add(colDto);
                        }
                    }

                }
            }

        }
        return colDtos;
    }

    @Override
    public TestVO getTestVO(Integer projectId) {
        TestVO testVO = new TestVO();
        TestProject testProject = testProjectMapper.selectById(projectId);
        ProjectVO projectVO = new ProjectVO();
        BeanUtils.copyProperties(testProject, projectVO);
        projectVO.setSerial_number(testProject.getSerialNumber());
        testVO.setProjectVOS(projectVO);
        Object data = redisTemplate.opsForHash().get("plcopen:test:col", projectId.toString());
        if (data == null) {
            //去数据库中获取数据
            lock.lock();
            Object doubleData = redisTemplate.opsForHash().get("plcopen:test:col", projectId.toString());
            if (doubleData==null){
                Map<Integer, List<TestColVO>> testColsCache = testColBean.buildTestColsCache();
                List<TestColVO> testColVOList = testColsCache.get(projectId);
                testVO.setTestColVOS(testColVOList);
            }else {
                List<TestColVO> testColVOList = (List<TestColVO>) doubleData;
                testVO.setTestColVOS(testColVOList);
            }
            lock.unlock();
        }else {
            List<TestColVO> testColVOList = (List<TestColVO>) data;
            testVO.setTestColVOS(testColVOList);
        }
        return testVO;

    }

    private String generateNextSerialNumber(String lastSerialNumber, String category) {
        int testNumber = -1;
        switch (category) {
            case "PLC基础功能测试软件":
                testNumber = 1;
                break;
            case "PLCopen合规性测试软件":
                testNumber = 2;
                break;
            case "PLC自动代码生成标准测试软件":
                testNumber = 3;
                break;
            case "电气控制标准化测试软件":
                testNumber = 4;
                break;
            case "PLCopen硬件测试":
                testNumber = 5;
                break;
            default:
                testNumber = -1; // 返回 -1 表示未找到
                break;
        }
        String prefix = "t" + testNumber;
        if (lastSerialNumber == null || lastSerialNumber.isEmpty()) {
            return prefix + "-1";
        }
        String[] parts = lastSerialNumber.split("-");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid serial number format");
        }
        int number = Integer.parseInt(parts[1]);
        return parts[0] + "-" + (number + 1);
    }

    private String generateNextItemChildSerial(String lastItemChildSerial, String category, Integer colId) {
        int testNumber = -1;
        switch (category) {
            case "PLC基础功能测试软件":
                testNumber = 1;
                break;
            case "PLCopen合规性测试软件":
                testNumber = 2;
                break;
            case "PLC自动代码生成标准测试软件":
                testNumber = 3;
                break;
            case "电气控制标准化测试软件":
                testNumber = 4;
                break;
            case "PLCopen硬件测试":
                testNumber = 5;
                break;
            default:
                testNumber = -1; // 返回 -1 表示未找到
                break;
        }
        String prefix = "t" + testNumber + "-" + colId + "-";
        if (lastItemChildSerial == null || lastItemChildSerial.isEmpty()) {
            return prefix + "1";
        }
        String[] parts = lastItemChildSerial.split("-");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid item child serial format");
        }
        int sortOrder = Integer.parseInt(parts[2]);

        // 增加排序数字
        sortOrder++;

        return prefix + sortOrder;
    }


    private String generateNextItemChildRuleSerial(String lastItemChildRuleSerial, String itemChildSerialByChilidId) {
        String prefixs[] = itemChildSerialByChilidId.split("-");
        String prefix = prefixs[0] + "-" + prefixs[1] + "-";
        if (lastItemChildRuleSerial == null || lastItemChildRuleSerial.isEmpty()) {
            return itemChildSerialByChilidId + "-1";
        }
        String[] parts = lastItemChildRuleSerial.split("-");
        if (parts.length != 4) {
            throw new IllegalArgumentException("Invalid item child rule serial format");
        }
        int secondNumber = Integer.parseInt(parts[2]);
        int thirdNumber = Integer.parseInt(parts[3]);

        // 增加第三个数字
        thirdNumber++;

        return prefix + secondNumber + "-" + thirdNumber;
    }


    private ProjectVO convertToProjectVO(TestProject testProject) {
        if (testProject == null) {
            return null;
        }
        ProjectVO projectVO = new ProjectVO();
        projectVO.setId(testProject.getId());
        projectVO.setTestName(testProject.getTestName());
        projectVO.setSerial_number(testProject.getSerialNumber());
        projectVO.setCompany(testProject.getCompany());
        projectVO.setCreateTime(testProject.getCreateTime());
        projectVO.setType(testProject.getType());
        projectVO.setLaboratory(testProject.getLaboratory());
        projectVO.setFlag(testProject.getFlag());
        projectVO.setPhone(testProject.getPhone());
        projectVO.setEmail(testProject.getEmail());

        return projectVO;
    }

    private List<Integer> getColIdsByProjectId(Integer projectId) {
        LambdaQueryWrapper<ProjectTestCol> projectTestColQueryWrapper = new LambdaQueryWrapper<>();
        projectTestColQueryWrapper.eq(ProjectTestCol::getProjectId, projectId)
                .select(ProjectTestCol::getColId);
        List<ProjectTestCol> projectTestColList = projectTestColMapper.selectList(projectTestColQueryWrapper);
        return projectTestColList.stream()
                .map(ProjectTestCol::getColId)
                .distinct()
                .collect(Collectors.toList());
    }

    private TestColVO mapToTestColVO(TestCol testCol) {
        TestColVO testColVO = new TestColVO();
        testColVO.setId(testCol.getId());
        testColVO.setNumber(testCol.getSerialNumber());
        testColVO.setTestItem(testCol.getTestItem());
        testColVO.setDescription(testCol.getDescription());
        testColVO.setExample(testCol.getExample());
        testColVO.setCategory(testCol.getCategory());
        testColVO.setFlag(testCol.getFlag());
        testColVO.setLevel(0);
        return testColVO;
    }

    private List<ItemChildVO> getItemChildVOList(Integer projectId, Integer testColId, String testColName) {
        List<ItemChildShow> itemChildShows;
        Map<Integer, Integer> childsMap = new HashMap<>();
        Map<Integer, String> childErrorMap = new HashMap<>();
        if (projectId != null) {
            LambdaQueryWrapper<ProjectItemChildShow> childLambdaQueryWrapper = new LambdaQueryWrapper<>();
            childLambdaQueryWrapper.eq(ProjectItemChildShow::getProjectId, projectId);
            List<ProjectItemChildShow> projectItemChildShowList = projectItemChildShowMapper.selectList(childLambdaQueryWrapper);
            for (ProjectItemChildShow projectItemChildShow : projectItemChildShowList) {
                childsMap.put(projectItemChildShow.getItemChildShowId(), projectItemChildShow.getIsPassed());
                childErrorMap.put(projectItemChildShow.getItemChildShowId(), projectItemChildShow.getErrorInfo());
            }
            List<Integer> itemChildShowIds = projectItemChildShowList.stream()
                    .map(ProjectItemChildShow::getItemChildShowId)
                    .distinct()
                    .collect(Collectors.toList());

            itemChildShows = itemChildShowMapper.selectList(
                    new LambdaQueryWrapper<ItemChildShow>()
                            .in(!itemChildShowIds.isEmpty(), ItemChildShow::getId, itemChildShowIds)
                            .eq(ItemChildShow::getItemColId, testColId)
            );


        } else {
            itemChildShows = itemChildShowMapper.selectList(
                    new LambdaQueryWrapper<ItemChildShow>()
                            .eq(ItemChildShow::getItemColId, testColId)
                            .eq(ItemChildShow::getIsCommon, 1)
            );
        }
        if (testColName.contains("BL")){
            itemChildShows = itemChildShows.stream().filter(itemChildShow -> itemChildShow.getItemChildSerial().contains("t2-1")).collect(Collectors.toList());
        }
        if (testColName.contains("CL")){
            itemChildShows = itemChildShows.stream().filter(itemChildShow -> itemChildShow.getItemChildSerial().contains("t2-2")).collect(Collectors.toList());
        }
        List<ItemChildVO> itemChildVOList = new ArrayList<>();
        for (ItemChildShow itemChildShow : itemChildShows) {
            ItemChildVO itemChildVO = new ItemChildVO();
            itemChildVO.setId(itemChildShow.getId());
            itemChildVO.setItemChild(itemChildShow.getItemChild());
            itemChildVO.setNumber(itemChildShow.getItemChildSerial());
            itemChildVO.setLevel(1);
            if (projectId != null) {
                Integer flag = childsMap.get(itemChildShow.getId());
                itemChildVO.setFlag(flag);
                itemChildVO.setErrorInfo(childErrorMap.get(itemChildShow.getId()));
            } else {
                itemChildVO.setFlag(itemChildShow.getFlag());
            }
            List<ItemChildRuleVO> itemChildRuleVOList = getItemChildRuleVOList(itemChildShow.getId(), projectId);
            if (itemChildRuleVOList.isEmpty()) {
                itemChildVO.setLevel(2);
            }
            itemChildRuleVOList.sort((o1, o2) -> {
                String[] o1Index = o1.getNumber().split("-");
                String[] o2Index = o2.getNumber().split("-");
                Integer o1Num = Integer.parseInt(o1Index[o1Index.length - 1]);
                Integer o2Num = Integer.parseInt(o2Index[o1Index.length - 1]);
                return o1Num - o2Num;
            });
            itemChildVO.setChildren(itemChildRuleVOList);
            itemChildVOList.add(itemChildVO);
        }
        return itemChildVOList;
    }

    private List<ItemChildVO> getItemChildVOList(Integer projectId, Integer testColId) {
        List<ItemChildShow> itemChildShows;
        Map<Integer, Integer> childsMap = new HashMap<>();
        Map<Integer, String> childErrorMap = new HashMap<>();
        if (projectId != null) {
            LambdaQueryWrapper<ProjectItemChildShow> childLambdaQueryWrapper = new LambdaQueryWrapper<>();
            childLambdaQueryWrapper.eq(ProjectItemChildShow::getProjectId, projectId);
            List<ProjectItemChildShow> projectItemChildShowList = projectItemChildShowMapper.selectList(childLambdaQueryWrapper);
            for (ProjectItemChildShow projectItemChildShow : projectItemChildShowList) {
                childsMap.put(projectItemChildShow.getItemChildShowId(), projectItemChildShow.getIsPassed());
                childErrorMap.put(projectItemChildShow.getItemChildShowId(), projectItemChildShow.getErrorInfo());
            }
            List<Integer> itemChildShowIds = projectItemChildShowList.stream()
                    .map(ProjectItemChildShow::getItemChildShowId)
                    .distinct()
                    .collect(Collectors.toList());

            itemChildShows = itemChildShowMapper.selectList(
                    new LambdaQueryWrapper<ItemChildShow>()
                            .in(!itemChildShowIds.isEmpty(), ItemChildShow::getId, itemChildShowIds)
                            .eq(ItemChildShow::getItemColId, testColId)
            );

        } else {
            itemChildShows = itemChildShowMapper.selectList(
                    new LambdaQueryWrapper<ItemChildShow>()
                            .eq(ItemChildShow::getItemColId, testColId)
                            .eq(ItemChildShow::getIsCommon, 1)
            );
        }

        List<ItemChildVO> itemChildVOList = new ArrayList<>();
        for (ItemChildShow itemChildShow : itemChildShows) {
            ItemChildVO itemChildVO = new ItemChildVO();
            itemChildVO.setId(itemChildShow.getId());
            itemChildVO.setItemChild(itemChildShow.getItemChild());
            itemChildVO.setNumber(itemChildShow.getItemChildSerial());
            itemChildVO.setLevel(1);
            if (projectId != null) {
                Integer flag = childsMap.get(itemChildShow.getId());
                itemChildVO.setFlag(flag);
                itemChildVO.setErrorInfo(childErrorMap.get(itemChildShow.getId()));
            } else {
                itemChildVO.setFlag(itemChildShow.getFlag());
            }
            List<ItemChildRuleVO> itemChildRuleVOList = getItemChildRuleVOList(itemChildShow.getId(), projectId);
            if (itemChildRuleVOList.isEmpty()) {
                itemChildVO.setLevel(2);
            }
            itemChildRuleVOList.sort((o1, o2) -> {
                String[] o1Index = o1.getNumber().split("-");
                String[] o2Index = o2.getNumber().split("-");
                Integer o1Num = Integer.parseInt(o1Index[o1Index.length - 1]);
                Integer o2Num = Integer.parseInt(o2Index[o1Index.length - 1]);
                return o1Num - o2Num;
            });
            itemChildVO.setChildren(itemChildRuleVOList);
            itemChildVOList.add(itemChildVO);
        }
        return itemChildVOList;
    }

    private List<Integer> getItemChildShowIdsByProjectId(Integer projectId) {
        LambdaQueryWrapper<ProjectItemChildShow> childLambdaQueryWrapper = new LambdaQueryWrapper<>();
        childLambdaQueryWrapper.eq(ProjectItemChildShow::getProjectId, projectId)
                .select(ProjectItemChildShow::getItemChildShowId);
        List<ProjectItemChildShow> projectItemChildShowList = projectItemChildShowMapper.selectList(childLambdaQueryWrapper);
        return projectItemChildShowList.stream()
                .map(ProjectItemChildShow::getItemChildShowId)
                .distinct()
                .collect(Collectors.toList());
    }

    private ItemChildVO mapToItemChildVO(ItemChildShow itemChildShow, Integer projectId) {
        ItemChildVO itemChildVO = new ItemChildVO();
        itemChildVO.setId(itemChildShow.getId());
        itemChildVO.setItemChild(itemChildShow.getItemChild());
        itemChildVO.setNumber(itemChildShow.getItemChildSerial());
        itemChildVO.setFlag(itemChildShow.getFlag());

        List<ItemChildRuleVO> itemChildRuleVOList = getItemChildRuleVOList(itemChildShow.getId(), projectId);
        itemChildVO.setChildren(itemChildRuleVOList);
        return itemChildVO;
    }

    private List<ItemChildRuleVO> getItemChildRuleVOList(Integer itemChildShowId, Integer projectId) {
        List<ItemChildRuleShow> itemChildRuleShows;
        Map<Integer, Integer> rulesMap = new HashMap<>();
        Map<Integer, String> ruleErrorMap = new HashMap<>();
        if (projectId != null) {
            LambdaQueryWrapper<ProjectItemChildRuleShow> ruleLambdaQueryWrapper = new LambdaQueryWrapper<>();
            ruleLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId);
            List<ProjectItemChildRuleShow> projectItemChildRuleShowList = projectItemChildRuleShowMapper.selectList(ruleLambdaQueryWrapper);
            for (ProjectItemChildRuleShow projectItemChildRuleShow : projectItemChildRuleShowList) {
                rulesMap.put(projectItemChildRuleShow.getItemChildRuleShowId(), projectItemChildRuleShow.getIsPassed());
                ruleErrorMap.put(projectItemChildRuleShow.getItemChildRuleShowId(), projectItemChildRuleShow.getErrorInfo());
            }
            List<Integer> itemChildRuleIds = projectItemChildRuleShowList.stream()
                    .map(ProjectItemChildRuleShow::getItemChildRuleShowId)
                    .distinct()
                    .collect(Collectors.toList());
            itemChildRuleShows = itemChildRuleShowMapper.selectList(
                    new LambdaQueryWrapper<ItemChildRuleShow>()
                            .in(!itemChildRuleIds.isEmpty(), ItemChildRuleShow::getId, itemChildRuleIds)
                            .eq(ItemChildRuleShow::getItemChildShowId, itemChildShowId)
            );
        } else {
            itemChildRuleShows = itemChildRuleShowMapper.selectList(
                    new LambdaQueryWrapper<ItemChildRuleShow>()
                            .eq(ItemChildRuleShow::getItemChildShowId, itemChildShowId)
            );
        }
        List<ItemChildRuleVO> itemChildRuleVOList = new ArrayList<>();
        for (ItemChildRuleShow itemChildRuleShow : itemChildRuleShows) {
            ItemChildRuleVO itemChildRuleVO = new ItemChildRuleVO();
            itemChildRuleVO.setId(itemChildRuleShow.getId());
            itemChildRuleVO.setItemChildRule(itemChildRuleShow.getItemChildRule());
            itemChildRuleVO.setNumber(itemChildRuleShow.getItemChildRuleSerial());
            itemChildRuleVO.setLevel(2);
            if (projectId != null) {
                Integer flag = rulesMap.get(itemChildRuleShow.getId());
                itemChildRuleVO.setFlag(flag);
                itemChildRuleVO.setErrorInfo(ruleErrorMap.get(itemChildRuleShow.getId()));
            } else {
                itemChildRuleVO.setFlag(itemChildRuleShow.getFlag());
            }

            itemChildRuleVOList.add(itemChildRuleVO);
        }
        return itemChildRuleVOList;
    }

    private List<Integer> getItemChildRuleShowIdsByProjectId(Integer projectId) {
        LambdaQueryWrapper<ProjectItemChildRuleShow> ruleLambdaQueryWrapper = new LambdaQueryWrapper<>();
        ruleLambdaQueryWrapper.eq(ProjectItemChildRuleShow::getProjectId, projectId)
                .select(ProjectItemChildRuleShow::getItemChildRuleShowId);
        List<ProjectItemChildRuleShow> projectItemChildRuleShowList = projectItemChildRuleShowMapper.selectList(ruleLambdaQueryWrapper);
        return projectItemChildRuleShowList.stream()
                .map(ProjectItemChildRuleShow::getItemChildRuleShowId)
                .distinct()
                .collect(Collectors.toList());
    }

}
