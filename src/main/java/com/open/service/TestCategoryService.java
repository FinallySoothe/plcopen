package com.open.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.open.entity.PO.TestCategory;

import java.util.List;

public interface TestCategoryService extends IService<TestCategory> {
    public List<String> getTestCategory();
}
