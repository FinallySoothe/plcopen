package com.open.entity.CacheBean;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.open.entity.PO.*;
import com.open.entity.VO.ItemChildRuleVO;
import com.open.entity.VO.ItemChildVO;
import com.open.entity.VO.TestColVO;
import com.open.mapper.*;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

@Component
public class TestColBean {
    @Autowired
    private RedisTemplate<String,Object> redisTemplate;
    @Autowired
    private TestProjectMapper projectMapper;
    @Autowired
    private ProjectTestColMapper projectTestColMapper;
    @Autowired
    private TestColMapper testColMapper;
    @Autowired
    private ItemChildShowMapper itemChildShowMapper;
    @Autowired
    private ProjectItemChildShowMapper projectItemChildShowMapper;
    @Autowired
    private ItemChildRuleShowMapper itemChildRuleShowMapper;
    @Autowired
    private ProjectItemChildRuleShowMapper projectItemChildRuleShowMapper;
    @PostConstruct
    public Map<Integer,List<TestColVO>> buildTestColsCache(){
        //从数据库中拿到ProjectId列表
        List<Integer> projectIds = projectMapper.selectList(new LambdaQueryWrapper<TestProject>().select(TestProject::getId)).stream().map(TestProject::getId).collect(Collectors.toList());
        //创建缓存
        return buildCache(projectIds);
    }

    private Map<Integer,List<TestColVO>> buildCache(List<Integer> projectIds) {
            Map<Integer,List<TestColVO>> testColMap = new HashMap<>();
            projectIds.forEach(projectId -> {
                //根据ProjectId批量查询testColVo
                List<TestColVO> testColVOList = batchBuildTestColVoListByProjectId(projectId);
                //根据TestColIds查询testChildVo
                List<Integer> testColIds = testColVOList.stream().map(TestColVO::getId).collect(Collectors.toList());
                Map<Integer,List<ItemChildVO>> childVOMap = batchBuildChildVoListByColId(projectId,testColIds);
                //根据childId,查询childRuleVo
                List<Integer> childIds = childVOMap.values().stream().flatMap(List::stream).map(ItemChildVO::getId).collect(Collectors.toList());
                Map<Integer,List<ItemChildRuleVO>> itemChildRuleMap = batchBuildChildRuleVoListByChildId(projectId,childIds);
                //组装数据
                for (TestColVO testColVO : testColVOList) {
                    List<ItemChildVO> itemChildVOList = childVOMap.getOrDefault(testColVO.getId(),Collections.emptyList());
                    for (ItemChildVO itemChildVO : itemChildVOList) {
                        List<ItemChildRuleVO> itemChildRuleVOS = itemChildRuleMap.getOrDefault(itemChildVO.getId(), Collections.emptyList());
                        itemChildVO.setChildren(itemChildRuleVOS);
                    }
                    testColVO.setChildren(itemChildVOList);
                }
                testColMap.put(projectId,testColVOList);
                redisTemplate.opsForHash().put("plcopen:test:col",projectId+"",testColVOList);
            });
            return testColMap;


    }

    private Map<Integer, List<ItemChildRuleVO>> batchBuildChildRuleVoListByChildId(Integer projectId, List<Integer> childIds) {
        Map<Integer, List<ItemChildRuleVO>> childVOMap = new HashMap<>();
        LambdaQueryWrapper<ProjectItemChildRuleShow> projectItemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
        projectItemChildRuleShowLambdaQueryWrapper.select(ProjectItemChildRuleShow::getItemChildRuleShowId,ProjectItemChildRuleShow::getErrorInfo,ProjectItemChildRuleShow::getIsPassed,ProjectItemChildRuleShow::getProjectId).eq(ProjectItemChildRuleShow::getProjectId,projectId);
        List<ProjectItemChildRuleShow> projectItemChildRuleShows = projectItemChildRuleShowMapper.selectList(projectItemChildRuleShowLambdaQueryWrapper);
        Map<Integer,ProjectItemChildRuleShow> map = new HashMap<>();
        projectItemChildRuleShows.forEach(projectItemChildRuleShow -> {
            map.put(projectItemChildRuleShow.getItemChildRuleShowId(),projectItemChildRuleShow);
        });
        for (Integer childId : childIds) {
            LambdaQueryWrapper<ItemChildRuleShow> itemChildRuleShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
            itemChildRuleShowLambdaQueryWrapper.eq(ItemChildRuleShow::getItemChildShowId,childId);
            List<ItemChildRuleShow> itemChildRuleShows = itemChildRuleShowMapper.selectList(itemChildRuleShowLambdaQueryWrapper);
            List<ItemChildRuleVO> itemChildRuleVOS = itemChildRuleShows.stream().map(itemChildRuleShow -> {
                ItemChildRuleVO itemChildRuleVO = new ItemChildRuleVO();
                BeanUtils.copyProperties(itemChildRuleShow, itemChildRuleVO);
                itemChildRuleVO.setNumber(itemChildRuleShow.getItemChildRuleSerial());
                ProjectItemChildRuleShow projectItemChildRuleShow = map.get(itemChildRuleVO.getId());
                if (projectItemChildRuleShow != null) {
                    itemChildRuleVO.setErrorInfo(map.get(itemChildRuleVO.getId()).getErrorInfo());
                    itemChildRuleVO.setFlag(map.get(itemChildRuleVO.getId()).getIsPassed());
                }
                return itemChildRuleVO;
            }).collect(Collectors.toList());
            childVOMap.put(childId,itemChildRuleVOS);
        }
        return childVOMap;
    }

    /**
     * 根据colId查询测试子项
     * @param projectId
     * @param testColIds
     * @return
     */
    private Map<Integer, List<ItemChildVO>> batchBuildChildVoListByColId(Integer projectId, List<Integer> testColIds) {
        Map<Integer, List<ItemChildVO>> childVOMap = new HashMap<>();
        LambdaQueryWrapper<ProjectItemChildShow> projectItemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
        projectItemChildShowLambdaQueryWrapper.select(ProjectItemChildShow::getItemChildShowId,ProjectItemChildShow::getIsPassed,ProjectItemChildShow::getErrorInfo,ProjectItemChildShow::getProjectId).eq(ProjectItemChildShow::getProjectId, projectId);
        List<ProjectItemChildShow> projectItemChildShows = projectItemChildShowMapper.selectList(projectItemChildShowLambdaQueryWrapper);
        Map<Integer,ProjectItemChildShow> map = new HashMap<>();
        projectItemChildShows.forEach(projectItemChildShow -> {map.put(projectItemChildShow.getItemChildShowId(),projectItemChildShow);});
        for (Integer testColId : testColIds) {
            LambdaQueryWrapper<ItemChildShow> itemChildShowLambdaQueryWrapper = new LambdaQueryWrapper<>();
            itemChildShowLambdaQueryWrapper.eq(ItemChildShow::getItemColId, testColId);
            List<ItemChildShow> itemChildShows = itemChildShowMapper.selectList(itemChildShowLambdaQueryWrapper);
            List<ItemChildVO> childVOS = itemChildShows.stream().map(itemChildShow -> {
                ItemChildVO itemChildVO = new ItemChildVO();
                BeanUtils.copyProperties(itemChildShow, itemChildVO);
                ProjectItemChildShow projectItemChildShow = map.get(itemChildShow.getId());
                itemChildVO.setNumber(itemChildShow.getItemChildSerial());
                if (projectItemChildShow != null) {
                    itemChildVO.setErrorInfo(map.get(itemChildShow.getId()).getErrorInfo());
                    itemChildVO.setFlag(map.get(itemChildVO.getId()).getIsPassed());
                }
                return itemChildVO;
            }).collect(Collectors.toList());
            childVOMap.put(testColId, childVOS);
        }
        return childVOMap;
    }

    /**
     * 通过projectId查询TestColVo
     * @param projectId
     * @return
     */
    private List<TestColVO> batchBuildTestColVoListByProjectId(Integer projectId) {
        List<TestColVO> testColVOList = new ArrayList<>();
        LambdaQueryWrapper<ProjectTestCol> projectTestColLambdaQueryWrapper = new LambdaQueryWrapper<>();
        projectTestColLambdaQueryWrapper.select(ProjectTestCol::getColId,ProjectTestCol::getErrorInfo,ProjectTestCol::getIsPassed,ProjectTestCol::getProjectId).in(ProjectTestCol::getProjectId, projectId);
        List<ProjectTestCol> projectTestCols = projectTestColMapper.selectList(projectTestColLambdaQueryWrapper);
        for (ProjectTestCol projectTestCol : projectTestCols) {
            TestColVO testColVO = new TestColVO();
            TestCol testCol = testColMapper.selectById(projectTestCol.getColId());
            BeanUtils.copyProperties(testCol,testColVO);
            testColVO.setNumber(testCol.getSerialNumber());
            testColVO.setErrorInfo(projectTestCol.getErrorInfo());
            testColVO.setFlag(projectTestCol.getIsPassed());
            testColVOList.add(testColVO);
        }
        return testColVOList;
    }

}
