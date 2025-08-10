package com.open.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.open.entity.PO.TestCategory;
import com.open.mapper.TestCategoryMapper;
import com.open.service.TestCategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class TestCategoryServiceImpl extends ServiceImpl<TestCategoryMapper, TestCategory> implements TestCategoryService {
    @Autowired
    private TestCategoryMapper testCategoryMapper;

    public List<String> getTestCategory() {
        LambdaQueryWrapper<TestCategory> queryWrapper = new LambdaQueryWrapper<>();
        List<TestCategory> queryCategory = testCategoryMapper.selectList(queryWrapper);
        List<String> list = new ArrayList<>();
        for (TestCategory testCategory : queryCategory) {
            list.add(testCategory.getCategory());
        }
        return list;
    }
}
