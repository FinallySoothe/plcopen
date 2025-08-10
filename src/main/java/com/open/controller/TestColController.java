package com.open.controller;

import com.open.common.R;
import com.open.entity.DTO.IsPassDTO;
import com.open.entity.DTO.TestInsertDTO;
import com.open.entity.DTO.TestUpdataDTO;
import com.open.entity.VO.ResultVO;
import com.open.entity.VO.TestDetailVO;
import com.open.entity.VO.TestVO;
import com.open.service.TestColService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.Comparator;
import java.util.List;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/6/12 14:44
 * @注释
 */
@RestController
@RequestMapping("/col")
public class TestColController {
    @Autowired
    private TestColService testColService;

    @GetMapping("/testCols")
    public  R<Page<TestVO>> getTestCols(int page,int size,String category, Integer projectId) {
        return R.ok(testColService.getTestCols(page, size, category, projectId));


    }
    @GetMapping("/getTestVo")
    public TestVO getTestVo(Integer projectId) {
        return testColService.getTestVO(projectId);
    }
    @GetMapping("/details")
    public  Mono<R<TestDetailVO>>getDetails(@RequestParam(required = false) Integer colId,
                                            @RequestParam(required = false) Integer childId,
                                            @RequestParam(required = false) Integer ruleId,
                                            @RequestParam(required = false) Integer projectId) {
        try {
            TestDetailVO testDetailVO = testColService.getDetails(colId, childId, ruleId,projectId);
            if (testDetailVO != null) {
                return Mono.just(R.ok(testDetailVO));
            }
        } catch (Exception e) {
            return Mono.just(R.fail(e.getMessage()));
        }
        return null;
    }
    @PostMapping("/updata")
    public  Mono<R<String>>getDetails(@RequestBody TestUpdataDTO testUpdataDTO) {
        try {
            ResultVO result = testColService.updateTest(testUpdataDTO);
            if (result != null) {
                if (result.isSuccess()) {
                    return Mono.just(R.ok(result.getMessage()));
                } else {
                    return Mono.just(R.fail(result.getMessage()));
                }
            } else {
                return Mono.just(R.fail("插入失败，未返回结果"));
            }
        } catch (Exception e) {
            return Mono.just(R.fail(e.getMessage()));
        }
    }
    @GetMapping("/testItems")
    public  Mono<R<List<String>>>getTestItems(@RequestParam String category,@RequestParam(required = false) Integer projectId) {
        try {
            List<String> testItems = testColService.getTestColList(category,projectId);
            if (testItems != null) {
                return Mono.just(R.ok(testItems));
            }
        } catch (Exception e) {
            return Mono.just(R.fail(e.getMessage()));
        }
        return null;
    }
    @GetMapping("/testChilds")
    public  Mono<R<List<String>>>getTestChild(@RequestParam String testItem,@RequestParam(required = false) Integer projectId) {
        try {
            List<String> testChilds = testColService.getTestColChildList(testItem,projectId);
            if (testChilds != null) {
                return Mono.just(R.ok(testChilds));
            }
        } catch (Exception e) {
            return Mono.just(R.fail(e.getMessage()));
        }
        return null;
    }
    @GetMapping("/testRules")
    public  Mono<R<List<String>>>getTestRule(@RequestParam String testItem,@RequestParam(required = false) Integer projectId) {
        try {
            List<String> testRules = testColService.getTestColChildRuleList(testItem,projectId);
            if (testRules != null) {
                return Mono.just(R.ok(testRules));
            }
        } catch (Exception e) {
            return Mono.just(R.fail(e.getMessage()));
        }
        return null;
    }
    @PostMapping("/insert")
    public  Mono<R<String>>insertTest(@RequestBody TestInsertDTO testInsertDTO) {
        try {
            ResultVO result = testColService.insertTest(testInsertDTO);
            if (result != null) {
                if (result.isSuccess()) {
                    return Mono.just(R.ok(result.getMessage()));
                } else {
                    return Mono.just(R.fail(result.getMessage()));
                }
            } else {
                return Mono.just(R.fail("插入失败，未返回结果"));
            }
        } catch (Exception e) {
            return Mono.just(R.fail(e.getMessage()));
        }
    }
    @DeleteMapping("/delete")
    public  Mono<R<String>>deleteTest(@RequestParam(required = false) Integer colId,
                                      @RequestParam(required = false) Integer childId,
                                      @RequestParam(required = false) Integer ruleId,
                                      @RequestParam(required = false) Integer projectId) {
        try {
            Boolean result = testColService.deleteTest(colId, childId, ruleId, projectId);
            if (result) {
                return Mono.just(R.ok("删除成功"));
            }
        } catch (Exception e) {
            return Mono.just(R.fail(e.getMessage()));
        }
        return null;
    }
    @PostMapping("/updatepass")
    public Mono<R<String>> updatePasa(@RequestBody IsPassDTO isPassDTO) {
        try {
            if (isPassDTO.getProjectId() == null) {
                return Mono.just(R.fail("公共测试项目不能设置是否通过，请从测试项目界面进入！"));
            }
            Boolean result = testColService.setIsPass(isPassDTO);
            if (result) {
                return Mono.just(R.ok("修改成功"));
            }
        } catch (Exception e) {
            return Mono.just(R.fail(e.getMessage()));
        }
        return null;
    }
}
